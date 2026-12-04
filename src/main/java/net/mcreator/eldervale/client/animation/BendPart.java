package net.mcreator.eldervale.client.animation;

import net.minecraft.client.model.geom.ModelPart;

public interface BendPart {
    void eldervale$setBend(float radians, float pivotPixels);
    float eldervale$getBend();
    float eldervale$getBendPivot();

    static BendPart of(ModelPart part) {
        return (BendPart)(Object)part;
    }

    static void copy(ModelPart source, ModelPart target) {
        BendPart src = of(source);
        of(target).eldervale$setBend(src.eldervale$getBend(), src.eldervale$getBendPivot());
    }
}
