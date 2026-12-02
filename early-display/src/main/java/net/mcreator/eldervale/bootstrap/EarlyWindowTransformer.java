package net.mcreator.eldervale.bootstrap;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import jdk.internal.org.objectweb.asm.ClassReader;
import jdk.internal.org.objectweb.asm.ClassVisitor;
import jdk.internal.org.objectweb.asm.ClassWriter;
import jdk.internal.org.objectweb.asm.Label;
import jdk.internal.org.objectweb.asm.MethodVisitor;
import jdk.internal.org.objectweb.asm.Opcodes;

/**
 * Replace only the drawing step of FML 4's DisplayWindow. Its native renderer
 * remains available and is called if our painter cannot run. Window creation,
 * GL context ownership, resize, crash reporting and handoff are untouched.
 */
final class EarlyWindowTransformer implements ClassFileTransformer, Opcodes {
    private static final String TARGET = "net/neoforged/fml/earlydisplay/DisplayWindow";
    private static final String DRAW = "paintFramebuffer";
    private static final String NATIVE = "eldervale$nativePaintFramebuffer";

    @Override
    public byte[] transform(Module module, ClassLoader loader, String name, Class<?> redefined,
                            ProtectionDomain domain, byte[] bytes) {
        if (!TARGET.equals(name) || redefined != null) return null;
        try {
            ClassReader reader = new ClassReader(bytes);
            // Validate the exact expected API before generating a replacement.
            boolean[] found = new boolean[4];
            reader.accept(new ClassVisitor(ASM8) {
                @Override
                public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] exceptions) {
                    if (method.equals(DRAW) && desc.equals("()V") && (access & (ACC_STATIC | ACC_ABSTRACT | ACC_NATIVE)) == 0) found[0] = true;
                    if (method.equals("getFramebufferTextureId") && desc.equals("()I")) found[1] = true;
                    if (method.equals("context") && desc.equals("()Lnet/neoforged/fml/earlydisplay/RenderElement$DisplayContext;")) found[2] = true;
                    if (method.equals(NATIVE)) found[3] = true;
                    return null;
                }
            }, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            if (!found[0] || !found[1] || !found[2] || found[3]) {
                System.err.println("[Eldervale Early Display] Unsupported FML drawing API; using native startup.");
                return null;
            }
            ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
            reader.accept(new ClassVisitor(ASM8, writer) {
                @Override
                public MethodVisitor visitMethod(int access, String method, String desc, String signature, String[] exceptions) {
                    if (method.equals(DRAW) && desc.equals("()V")) {
                        // Move original implementation unchanged; existing FML callers still call DRAW.
                        MethodVisitor original = super.visitMethod(ACC_PRIVATE | ACC_SYNTHETIC, NATIVE, desc, signature, exceptions);
                        wrapper(super.visitMethod(access, DRAW, desc, signature, exceptions));
                        return original;
                    }
                    return super.visitMethod(access, method, desc, signature, exceptions);
                }
            }, 0);
            byte[] patched = writer.toByteArray();
            System.out.println("[Eldervale Early Display] FML painter hooked.");
            return patched;
        } catch (RuntimeException | LinkageError failure) {
            System.err.println("[Eldervale Early Display] Native startup retained: " + failure);
            return null;
        }
    }

    /**
     * Resolve the bridge through the system class loader, not FML's isolated
     * SERVICE layer. The bytecode references only java.base classes and FML.
     */
    private static void wrapper(MethodVisitor mv) {
        Label start = new Label(), end = new Label(), error = new Label(), fallback = new Label();
        mv.visitCode();
        mv.visitTryCatchBlock(start, end, error, "java/lang/Throwable");
        mv.visitLabel(start);
        mv.visitLdcInsn("net.mcreator.eldervale.bootstrap.StartupArt");
        mv.visitInsn(ICONST_1);
        mv.visitMethodInsn(INVOKESTATIC, "java/lang/ClassLoader", "getSystemClassLoader", "()Ljava/lang/ClassLoader;", false);
        mv.visitMethodInsn(INVOKESTATIC, "java/lang/Class", "forName", "(Ljava/lang/String;ZLjava/lang/ClassLoader;)Ljava/lang/Class;", false);
        mv.visitLdcInsn("paint");
        mv.visitInsn(ICONST_1);
        mv.visitTypeInsn(ANEWARRAY, "java/lang/Class");
        mv.visitInsn(DUP);
        mv.visitInsn(ICONST_0);
        mv.visitLdcInsn(jdk.internal.org.objectweb.asm.Type.getType("Ljava/lang/Object;"));
        mv.visitInsn(AASTORE);
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/Class", "getMethod", "(Ljava/lang/String;[Ljava/lang/Class;)Ljava/lang/reflect/Method;", false);
        mv.visitInsn(ACONST_NULL);
        mv.visitInsn(ICONST_1);
        mv.visitTypeInsn(ANEWARRAY, "java/lang/Object");
        mv.visitInsn(DUP);
        mv.visitInsn(ICONST_0);
        mv.visitVarInsn(ALOAD, 0);
        mv.visitInsn(AASTORE);
        mv.visitMethodInsn(INVOKEVIRTUAL, "java/lang/reflect/Method", "invoke", "(Ljava/lang/Object;[Ljava/lang/Object;)Ljava/lang/Object;", false);
        mv.visitFieldInsn(GETSTATIC, "java/lang/Boolean", "TRUE", "Ljava/lang/Boolean;");
        mv.visitJumpInsn(IF_ACMPNE, fallback);
        mv.visitLabel(end);
        mv.visitInsn(RETURN);
        mv.visitLabel(error);
        mv.visitFrame(F_SAME1, 0, null, 1, new Object[]{"java/lang/Throwable"});
        mv.visitInsn(POP);
        mv.visitLabel(fallback);
        mv.visitFrame(F_SAME, 0, null, 0, null);
        mv.visitVarInsn(ALOAD, 0);
        mv.visitMethodInsn(INVOKESPECIAL, TARGET, NATIVE, "()V", false);
        mv.visitInsn(RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }
}
