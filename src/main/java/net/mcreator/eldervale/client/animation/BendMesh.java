package net.mcreator.eldervale.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Generates a two-segment limb from the ORIGINAL baked cuboid.
 * UVs, colors and texture layers are not replaced. The shared joint ring rotates
 * by half the bend angle, so both pieces meet without an open seam.
 */
public final class BendMesh {
    private static final float EPS = 0.0001f;
    private BendMesh() {}

    private record V(float x, float y, float z, float u, float v) {
        static V of(ModelPart.Vertex v) { return new V(v.pos.x(), v.pos.y(), v.pos.z(), v.u, v.v); }
        V mix(V b, float t) {
            return new V(x+(b.x-x)*t, y+(b.y-y)*t, z+(b.z-z)*t, u+(b.u-u)*t, v+(b.v-v)*t);
        }
        V rotate(float angle, float pivot) {
            float c = (float)Math.cos(angle), s = (float)Math.sin(angle), dy = y-pivot;
            return new V(x, pivot+dy*c-z*s, dy*s+z*c, u, v);
        }
        Vector3f xyz() { return new Vector3f(x,y,z); }
    }

    public static void render(ModelPart.Cube cube, PoseStack.Pose pose, VertexConsumer out,
                              int light, int overlay, int color, float bend, float pivot) {
        for (ModelPart.Polygon polygon : cube.polygons) {
            if (polygon == null || polygon.vertices.length < 3) continue;
            List<V> original = new ArrayList<>(4);
            float min = Float.POSITIVE_INFINITY, max = Float.NEGATIVE_INFINITY;
            for (ModelPart.Vertex vertex : polygon.vertices) {
                V v = V.of(vertex);
                original.add(v);
                min = Math.min(min, v.y);
                max = Math.max(max, v.y);
            }
            if (min < pivot-EPS && max > pivot+EPS) {
                emit(clip(original,pivot,false), polygon.normal, pose,out,light,overlay,color,bend,pivot,false);
                emit(clip(original,pivot,true), polygon.normal, pose,out,light,overlay,color,bend,pivot,true);
            } else {
                emit(original,polygon.normal,pose,out,light,overlay,color,bend,pivot,min >= pivot-EPS);
            }
        }
    }

    private static List<V> clip(List<V> list, float pivot, boolean lower) {
        List<V> result = new ArrayList<>(5);
        for (int i=0; i<list.size(); i++) {
            V a=list.get(i), b=list.get((i+1)%list.size());
            boolean ai=lower?a.y>=pivot:a.y<=pivot, bi=lower?b.y>=pivot:b.y<=pivot;
            if (ai) result.add(a);
            if (ai != bi) {
                float t=(pivot-a.y)/(b.y-a.y);
                V v=a.mix(b,t);
                result.add(new V(v.x,pivot,v.z,v.u,v.v));
            }
        }
        return result;
    }

    private static void emit(List<V> vertices, Vector3f originalNormal, PoseStack.Pose pose, VertexConsumer out,
                             int light, int overlay, int color, float bend, float pivot, boolean lower) {
        if (vertices.size()<3) return;
        List<V> transformed = new ArrayList<>(vertices.size());
        for (V v:vertices) {
            float angle=Math.abs(v.y-pivot)<EPS ? bend*.5f : lower ? bend : 0;
            transformed.add(v.rotate(angle,pivot));
        }
        Vector3f expected=new Vector3f(originalNormal).rotateX(lower ? bend : 0);
        Vector3f norm=new Vector3f(transformed.get(1).xyz()).sub(transformed.get(0).xyz())
                .cross(new Vector3f(transformed.get(2).xyz()).sub(transformed.get(0).xyz()));
        if (norm.lengthSquared()<EPS) norm.set(expected);
        else {
            norm.normalize();
            if (norm.dot(expected)<0) norm.negate();
        }
        if (transformed.size()==4) {
            for (V v:transformed) vertex(v,norm,pose,out,light,overlay,color);
        } else {
            // VertexConsumer entity render types consume QUADS. A repeated last
            // vertex safely represents a triangle when a custom cube clips oddly.
            for (int i=1;i<transformed.size()-1;i++) {
                vertex(transformed.get(0),norm,pose,out,light,overlay,color);
                vertex(transformed.get(i),norm,pose,out,light,overlay,color);
                V v=transformed.get(i+1);
                vertex(v,norm,pose,out,light,overlay,color);
                vertex(v,norm,pose,out,light,overlay,color);
            }
        }
    }

    private static void vertex(V v, Vector3f n, PoseStack.Pose pose, VertexConsumer out,
                               int light,int overlay,int color) {
        out.addVertex(pose,v.x/16f,v.y/16f,v.z/16f)
                .setColor(color).setUv(v.u,v.v).setOverlay(overlay).setLight(light)
                .setNormal(pose,n.x(),n.y(),n.z());
    }
}
