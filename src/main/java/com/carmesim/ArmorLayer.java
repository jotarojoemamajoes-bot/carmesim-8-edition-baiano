package com.carmesim;

import com.carmesim.entity.GhoulEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import java.util.*;

/** Kakujas (uma por kagune, em duas formas) e exoesqueletos Arata. */
public class ArmorLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final int HEAD = 0, BODY = 1, RARM = 2, LARM = 3, RLEG = 4, LLEG = 5;
    private record Piece(int part, ModelPart cube) {}
    private static final Map<String, List<Piece>> CACHE = new HashMap<>();

    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    public ArmorLayer(RenderLayerParent<T, M> parent) { super(parent); }

    private static void box(List<Piece> out, int part, float x, float y, float z, float w, float h, float d, float rx, float rz) {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("c", CubeListBuilder.create().texOffs(0, 0).addBox(-w / 2, -h / 2, -d / 2, w, h, d),
                PartPose.offsetAndRotation(x, y, z, rx, 0, rz));
        out.add(new Piece(part, LayerDefinition.create(mesh, 64, 64).bakeRoot()));
    }

    private static void box(List<Piece> out, int part, float x, float y, float z, float w, float h, float d) {
        box(out, part, x, y, z, w, h, d, 0, 0);
    }

    /** Cada kagune tem máscara, tronco, braços e adornos próprios. */
    private static List<Piece> kakuja(Organ organ, int level) {
        List<Piece> o = new ArrayList<>();
        boolean full = level == 2;
        int[] sides = full ? new int[]{-1, 1} : new int[]{-1};
        switch (organ) {
            case LAMINA -> { // elmo de crista e braços-espada
                box(o, HEAD, full ? 0 : -2, -4, -4.6F, full ? 8.8F : 4.4F, 8, 0.9F);
                for (int i = 0; i < 4; i++) box(o, HEAD, 0, -9.5F - i * 0.3F, -3 + i * 2.2F, 0.8F, 4 - i * 0.5F, 2);
                box(o, BODY, full ? 0 : -2.5F, 4, -0.2F, full ? 9 : 4.4F, 7, 5);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM;
                    box(o, arm, s, 6, 0, 5, 9, 5);
                    box(o, arm, s * 2.5F, 13, 0, 1, 18, 3.2F);
                    box(o, arm, s * 3.5F, -3, 0, 1, 7, 2.5F, 0, s * 0.7F);
                }
                if (full) for (int s = -1; s <= 1; s += 2) box(o, BODY, s * 4, 3, 4, 1, 16, 2.5F, 0.3F, -s * 0.5F);
            }
            case CHICOTE -> { // mandíbula aberta e tentáculos serpenteando
                box(o, HEAD, full ? 0 : -2, -6, -4.6F, full ? 8.8F : 4.4F, 4.5F, 0.9F);
                box(o, HEAD, 0, 0.8F, -4.4F, 7, 1.6F, 2);
                for (int i = -3; i <= 3; i += 2) box(o, HEAD, i, -0.8F, -5, 0.7F, 2, 0.7F);
                for (int i = 0; i < 4; i++) box(o, BODY, 0, 1.5F + i * 3, 0, 9 - i % 2, 1.4F, 5.4F, 0, (i % 2 - 0.5F) * 0.4F);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM;
                    for (int i = 0; i < 10; i++) box(o, arm, s + (float) Math.sin(i * 1.3) * 2.8F, i * 1.3F,
                            (float) Math.cos(i * 1.3) * 2.8F, 2, 1.8F, 2);
                    for (int i = 0; i < 7; i++) box(o, arm, s * (1 + i), 12 + i * 1.6F, (float) Math.sin(i) * 2, 1.8F - i * 0.18F, 2.2F, 1.8F - i * 0.18F);
                }
                if (full) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 7; i++)
                    box(o, BODY, s * (3 + i * 1.7F), 4 - (float) Math.sin(i * 0.7) * 6, 3.5F + i * 0.5F, 2.4F - i * 0.2F, 2.4F - i * 0.2F, 2);
            }
            case ESPINHOS -> { // coroa de cristais
                box(o, HEAD, full ? 0 : -2, -3, -4.6F, full ? 8.6F : 4.2F, 5, 0.8F);
                for (int i = full ? -3 : -3; i <= (full ? 3 : 0); i++) box(o, HEAD, i * 1.4F, -10 - (3 - Math.abs(i)), 0, 0.9F, 4 + (3 - Math.abs(i)), 0.9F, 0, i * 0.18F);
                box(o, BODY, 0, 2, full ? 0 : 2.4F, full ? 9 : 6, 5, full ? 5.4F : 1.2F);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM;
                    box(o, arm, s, 0, 0, 5.4F, 4, 5.4F);
                    for (int i = 0; i < 6; i++) box(o, arm, s * (2 + i % 3), -5 - i % 2 * 3 + i * 0.6F, -2 + i * 0.8F, 1.1F, 8 - i % 3 * 2, 1.1F, 0.2F, s * (0.25F + i * 0.17F));
                    box(o, arm, s * 2.8F, 9, 0, 1, 8, 1);
                }
                if (full) for (int i = -2; i <= 2; i++) box(o, BODY, i * 3, -2 - (2 - Math.abs(i)) * 2, 5, 1.3F, 13 - Math.abs(i) * 2, 1.3F, 0.35F, i * 0.3F);
            }
            case CARAPACA -> { // armadura de placas, larga e pesada
                box(o, HEAD, full ? 0 : -2.3F, -4, -4.8F, full ? 9 : 4.6F, 9, 1.4F);
                if (full) box(o, HEAD, 0, -9, 0, 9.6F, 2, 9.6F);
                for (int i = 0; i < 3; i++) box(o, BODY, full ? 0 : -2.5F, 2 + i * 3.6F, -0.3F, full ? 11 - i : 5.4F, 3.4F, 6.4F - i * 0.3F);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM, leg = s < 0 ? RLEG : LLEG;
                    box(o, arm, s * 2.5F, -2, 0, 7, 6, 8, 0, s * 0.25F);
                    box(o, arm, s * 1.5F, 7, 0, 6.6F, 8, 6.6F);
                    box(o, arm, s * 5.5F, 7, 0, 1.4F, 15, 10);
                    if (full) box(o, leg, 0, 5, 0, 5.8F, 9, 5.8F);
                }
                if (full) box(o, BODY, 0, 3, 4.2F, 12, 9, 2.4F);
            }
            case CAUDA -> { // réptil: focinho, escamas em crista e cauda
                box(o, HEAD, full ? 0 : -2, -5, -4.6F, full ? 8.8F : 4.4F, 6, 0.9F);
                box(o, HEAD, 0, -1.5F, -6, 4.5F, 3, 3.5F);
                for (int i = 0; i < 6; i++) box(o, BODY, full ? 0 : -2.2F, 1 + i * 1.9F, 0, full ? 8.8F : 4.4F, 1.5F, 5 + i % 2);
                for (int i = 0; i < 9; i++) box(o, BODY, 0, 9 + i * 0.7F, 3 + i * 2.1F, 4 - i * 0.35F, 4 - i * 0.35F, 2.4F);
                for (int i = 0; i < 5; i++) box(o, BODY, 0, 1 + i * 2.2F, 3.6F, 1, 3.5F - i * 0.3F, 2.5F, -0.6F, 0);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM, leg = s < 0 ? RLEG : LLEG;
                    box(o, arm, s, 7, 0, 5, 7, 5);
                    for (int i = -1; i <= 1; i++) box(o, arm, s + i * 1.6F, 12, -1.5F, 0.8F, 5, 0.8F, -0.25F, 0);
                    if (full) box(o, leg, 0, 8, -0.5F, 5.2F, 7, 5.6F);
                }
            }
            case ASAS -> { // máscara de ave e asas de penas
                box(o, HEAD, full ? 0 : -2, -5, -4.6F, full ? 8.8F : 4.4F, 6, 0.9F);
                box(o, HEAD, 0, -3, -6.5F, 2.4F, 2.4F, 3.5F);
                box(o, HEAD, 0, -2.2F, -8.8F, 1.2F, 1.2F, 2);
                box(o, BODY, 0, 1.5F, 0, full ? 10 : 6, 4, 6);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM;
                    for (int i = 0; i < 5; i++) box(o, arm, s * 3, 1 + i * 2.2F, 1.5F, 0.6F, 2, 6 + i, 0.4F, 0);
                    int layers = full ? 9 : 5;
                    for (int i = 0; i < layers; i++) box(o, BODY, s * (4 + i * 2.2F), -1 + i * 0.4F + (full ? 0 : 2),
                            3.5F + i * 0.3F, 2.2F, 9 + (float) Math.sin(i * 0.5) * 8, 0.6F, 0.2F, -s * (0.2F + i * 0.1F));
                }
            }
            case ARANHA -> { // oito olhos, quelíceras e abdômen
                box(o, HEAD, full ? 0 : -2, -4, -4.6F, full ? 8.8F : 4.4F, 8.4F, 0.8F);
                for (int i = 0; i < (full ? 8 : 4); i++) box(o, HEAD, -3 + (i % 4) * (full ? 2 : 0.9F), -6 + i / 4 * 1.8F, -5.2F, 0.9F, 0.9F, 0.9F);
                for (int s = -1; s <= 1; s += 2) box(o, HEAD, s * 2, 0.6F, -5, 1.1F, 4, 1.1F, -0.3F, s * 0.3F);
                box(o, BODY, 0, 4, 0, 8.6F, 6, 5);
                box(o, BODY, 0, 10, full ? 6 : 4, full ? 9 : 6, full ? 8 : 5, full ? 9 : 5, -0.3F, 0);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM;
                    box(o, arm, s, 8, 0, 4.6F, 6, 4.6F);
                    box(o, arm, s * 2, 14, -1, 1, 8, 1, -0.3F, -s * 0.2F);
                    for (int i = 0; i < 3; i++) {
                        box(o, BODY, s * 8, 1 + i * 3.5F, 3.5F, 11, 1.1F, 1.1F, 0, -s * (0.7F - i * 0.35F));
                        box(o, BODY, s * 13, i * 6, 3.5F, 1, 11, 1, 0, -s * 0.2F);
                    }
                }
            }
            case MACA -> { // cabeça de touro e punhos-marreta
                box(o, HEAD, full ? 0 : -2, -4, -4.8F, full ? 9 : 4.6F, 8.8F, 1.2F);
                box(o, HEAD, 0, -1.5F, -6, 5, 3, 1.6F);
                for (int s = -1; s <= 1; s += 2) {
                    if (!full && s > 0) continue;
                    box(o, HEAD, s * 6, -7, -1, 4, 2, 2);
                    box(o, HEAD, s * 7.8F, -9.5F, -1, 1.6F, 4, 1.6F);
                }
                box(o, BODY, full ? 0 : -2.5F, 3, 0, full ? 12 : 6, 6, 7);
                box(o, BODY, 0, 9, 0, full ? 9 : 5, 6, 5.6F);
                for (int s : sides) {
                    int arm = s < 0 ? RARM : LARM, leg = s < 0 ? RLEG : LLEG;
                    box(o, arm, s * 1.5F, 3, 0, 6, 9, 6);
                    box(o, arm, s * 2, 12, 0, full ? 10 : 8, full ? 9 : 7, full ? 10 : 8);
                    for (int i = -1; i <= 1; i++) box(o, arm, s * 2 + i * 3, 17.5F, -2, 1.6F, 3, 1.6F);
                    if (full) box(o, leg, 0, 7, 0, 6, 10, 6);
                }
            }
        }
        return o;
    }

    private static List<Piece> coat_coat() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, -2.80F, 6.00F, 0.00F, 3.20F, 12.40F, 4.80F, 0.00F, 0.00F);
        box(o, 1, -2.20F, 2.00F, -2.55F, 1.40F, 4.50F, 0.40F, 0.00F, 0.45F);
        box(o, 2, -1.00F, 4.00F, 0.00F, 4.70F, 12.00F, 4.70F, 0.00F, 0.00F);
        box(o, 4, -0.15F, 4.00F, -2.25F, 4.50F, 9.00F, 0.50F, 0.00F, 0.00F);
        box(o, 4, -0.15F, 4.00F, 2.25F, 4.50F, 9.00F, 0.50F, 0.00F, 0.00F);
        box(o, 4, -2.20F, 4.00F, 0.00F, 0.50F, 9.00F, 4.60F, 0.00F, 0.00F);
        box(o, 1, 2.80F, 6.00F, 0.00F, 3.20F, 12.40F, 4.80F, 0.00F, 0.00F);
        box(o, 1, 2.20F, 2.00F, -2.55F, 1.40F, 4.50F, 0.40F, 0.00F, -0.45F);
        box(o, 3, 1.00F, 4.00F, 0.00F, 4.70F, 12.00F, 4.70F, 0.00F, 0.00F);
        box(o, 5, 0.15F, 4.00F, -2.25F, 4.50F, 9.00F, 0.50F, 0.00F, 0.00F);
        box(o, 5, 0.15F, 4.00F, 2.25F, 4.50F, 9.00F, 0.50F, 0.00F, 0.00F);
        box(o, 5, 2.20F, 4.00F, 0.00F, 0.50F, 9.00F, 4.60F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 6.00F, 2.10F, 8.60F, 12.40F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 9.50F, -2.20F, 3.00F, 5.40F, 0.40F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> coat_dark() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 3.40F, -2.15F, 2.60F, 6.60F, 0.30F, 0.00F, 0.00F);
        box(o, 1, 1.00F, 9.40F, -2.85F, 1.80F, 1.90F, 0.30F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> coat_metal() {
        List<Piece> o = new ArrayList<>();
        box(o, 2, -1.00F, 8.80F, 0.00F, 4.90F, 0.70F, 4.90F, 0.00F, 0.00F);
        box(o, 3, 1.00F, 8.80F, 0.00F, 4.90F, 0.70F, 4.90F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 3.60F, -2.40F, 0.90F, 5.60F, 0.30F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 9.40F, 0.00F, 9.40F, 1.30F, 5.40F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> arata1_plate() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 6.00F, 0.00F, 8.60F, 12.20F, 4.60F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 3.00F, -2.80F, 8.80F, 5.00F, 1.40F, -0.12F, 0.00F);
        box(o, 1, 0.00F, 7.40F, -2.60F, 6.00F, 1.30F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 9.10F, -2.60F, 5.00F, 1.30F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 10.80F, -2.60F, 4.00F, 1.30F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 4.00F, 3.00F, 6.00F, 7.00F, 1.60F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -8.60F, 0.00F, 9.00F, 1.40F, 9.00F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -4.00F, 4.60F, 9.00F, 9.00F, 1.20F, 0.00F, 0.00F);
        box(o, 0, -4.60F, -4.00F, 0.50F, 1.20F, 8.00F, 8.00F, 0.00F, 0.00F);
        box(o, 2, -1.60F, -1.60F, 0.00F, 6.40F, 3.40F, 6.60F, 0.00F, -0.20F);
        box(o, 2, -1.00F, 3.00F, 0.00F, 4.80F, 5.00F, 4.80F, 0.00F, 0.00F);
        box(o, 2, -1.00F, 8.00F, 0.00F, 5.40F, 4.60F, 5.40F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 3.00F, 0.00F, 4.80F, 6.00F, 4.80F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 9.00F, 0.00F, 5.20F, 4.60F, 5.20F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 11.30F, -0.80F, 5.40F, 1.80F, 6.40F, 0.00F, 0.00F);
        box(o, 0, 4.60F, -4.00F, 0.50F, 1.20F, 8.00F, 8.00F, 0.00F, 0.00F);
        box(o, 3, 1.60F, -1.60F, 0.00F, 6.40F, 3.40F, 6.60F, 0.00F, 0.20F);
        box(o, 3, 1.00F, 3.00F, 0.00F, 4.80F, 5.00F, 4.80F, 0.00F, 0.00F);
        box(o, 3, 1.00F, 8.00F, 0.00F, 5.40F, 4.60F, 5.40F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 3.00F, 0.00F, 4.80F, 6.00F, 4.80F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 9.00F, 0.00F, 5.20F, 4.60F, 5.20F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 11.30F, -0.80F, 5.40F, 1.80F, 6.40F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -0.40F, -4.00F, 5.00F, 1.60F, 1.40F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> arata1_trim() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 5.80F, -2.90F, 7.60F, 0.80F, 1.20F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 11.40F, 0.00F, 9.00F, 1.30F, 5.20F, 0.00F, 0.00F);
        box(o, 0, -4.80F, -6.00F, -1.00F, 1.20F, 1.20F, 6.00F, 0.00F, 0.00F);
        box(o, 2, -1.90F, 0.60F, 0.00F, 6.00F, 0.90F, 6.00F, 0.00F, -0.20F);
        box(o, 2, -1.00F, 10.40F, 0.00F, 5.60F, 0.80F, 5.60F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 6.20F, -2.40F, 3.40F, 2.20F, 1.40F, 0.00F, 0.00F);
        box(o, 0, 4.80F, -6.00F, -1.00F, 1.20F, 1.20F, 6.00F, 0.00F, 0.00F);
        box(o, 3, 1.90F, 0.60F, 0.00F, 6.00F, 0.90F, 6.00F, 0.00F, 0.20F);
        box(o, 3, 1.00F, 10.40F, 0.00F, 5.60F, 0.80F, 5.60F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 6.20F, -2.40F, 3.40F, 2.20F, 1.40F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> arata1_glow() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 3.00F, -3.70F, 2.00F, 2.00F, 0.50F, 0.00F, 0.79F);
        box(o, 1, 0.00F, 2.00F, 3.90F, 3.00F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 4.20F, 3.90F, 2.40F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 6.40F, 3.90F, 1.80F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 2, -3.80F, 8.00F, 0.00F, 0.30F, 2.80F, 1.00F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 9.00F, -2.75F, 1.00F, 2.60F, 0.30F, 0.00F, 0.00F);
        box(o, 3, 3.80F, 8.00F, 0.00F, 0.30F, 2.80F, 1.00F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 9.00F, -2.75F, 1.00F, 2.60F, 0.30F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> arata2_plate() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 6.00F, 0.00F, 8.60F, 12.20F, 4.60F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 3.00F, -2.80F, 8.80F, 5.00F, 1.40F, -0.12F, 0.00F);
        box(o, 1, 0.00F, 7.40F, -2.60F, 6.00F, 1.30F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 9.10F, -2.60F, 5.00F, 1.30F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 10.80F, -2.60F, 4.00F, 1.30F, 0.80F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 4.00F, 3.00F, 6.00F, 7.00F, 1.60F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -8.60F, 0.00F, 9.00F, 1.40F, 9.00F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -4.00F, 4.60F, 9.00F, 9.00F, 1.20F, 0.00F, 0.00F);
        box(o, 0, -4.60F, -4.00F, 0.50F, 1.20F, 8.00F, 8.00F, 0.00F, 0.00F);
        box(o, 2, -1.60F, -1.60F, 0.00F, 6.40F, 3.40F, 6.60F, 0.00F, -0.20F);
        box(o, 2, -1.00F, 3.00F, 0.00F, 4.80F, 5.00F, 4.80F, 0.00F, 0.00F);
        box(o, 2, -1.00F, 8.00F, 0.00F, 5.40F, 4.60F, 5.40F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 3.00F, 0.00F, 4.80F, 6.00F, 4.80F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 9.00F, 0.00F, 5.20F, 4.60F, 5.20F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 11.30F, -0.80F, 5.40F, 1.80F, 6.40F, 0.00F, 0.00F);
        box(o, 0, 4.60F, -4.00F, 0.50F, 1.20F, 8.00F, 8.00F, 0.00F, 0.00F);
        box(o, 3, 1.60F, -1.60F, 0.00F, 6.40F, 3.40F, 6.60F, 0.00F, 0.20F);
        box(o, 3, 1.00F, 3.00F, 0.00F, 4.80F, 5.00F, 4.80F, 0.00F, 0.00F);
        box(o, 3, 1.00F, 8.00F, 0.00F, 5.40F, 4.60F, 5.40F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 3.00F, 0.00F, 4.80F, 6.00F, 4.80F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 9.00F, 0.00F, 5.20F, 4.60F, 5.20F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 11.30F, -0.80F, 5.40F, 1.80F, 6.40F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -0.40F, -4.00F, 5.00F, 1.60F, 1.40F, 0.00F, 0.00F);
        box(o, 2, -4.00F, -3.80F, 0.00F, 1.80F, 4.50F, 4.60F, 0.00F, -0.55F);
        box(o, 1, -3.40F, 1.00F, 4.60F, 2.00F, 11.00F, 1.40F, 0.30F, 0.35F);
        box(o, 3, 4.00F, -3.80F, 0.00F, 1.80F, 4.50F, 4.60F, 0.00F, 0.55F);
        box(o, 1, 3.40F, 1.00F, 4.60F, 2.00F, 11.00F, 1.40F, 0.30F, -0.35F);
        return o;
    }

    private static List<Piece> arata2_trim() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 5.80F, -2.90F, 7.60F, 0.80F, 1.20F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 11.40F, 0.00F, 9.00F, 1.30F, 5.20F, 0.00F, 0.00F);
        box(o, 0, -4.80F, -6.00F, -1.00F, 1.20F, 1.20F, 6.00F, 0.00F, 0.00F);
        box(o, 2, -1.90F, 0.60F, 0.00F, 6.00F, 0.90F, 6.00F, 0.00F, -0.20F);
        box(o, 2, -1.00F, 10.40F, 0.00F, 5.60F, 0.80F, 5.60F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 6.20F, -2.40F, 3.40F, 2.20F, 1.40F, 0.00F, 0.00F);
        box(o, 0, 4.80F, -6.00F, -1.00F, 1.20F, 1.20F, 6.00F, 0.00F, 0.00F);
        box(o, 3, 1.90F, 0.60F, 0.00F, 6.00F, 0.90F, 6.00F, 0.00F, 0.20F);
        box(o, 3, 1.00F, 10.40F, 0.00F, 5.60F, 0.80F, 5.60F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 6.20F, -2.40F, 3.40F, 2.20F, 1.40F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -10.00F, 0.50F, 1.20F, 2.00F, 8.00F, 0.00F, 0.00F);
        return o;
    }

    private static List<Piece> arata2_glow() {
        List<Piece> o = new ArrayList<>();
        box(o, 1, 0.00F, 3.00F, -3.70F, 2.00F, 2.00F, 0.50F, 0.00F, 0.79F);
        box(o, 1, 0.00F, 2.00F, 3.90F, 3.00F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 4.20F, 3.90F, 2.40F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 1, 0.00F, 6.40F, 3.90F, 1.80F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 2, -3.80F, 8.00F, 0.00F, 0.30F, 2.80F, 1.00F, 0.00F, 0.00F);
        box(o, 4, 0.00F, 9.00F, -2.75F, 1.00F, 2.60F, 0.30F, 0.00F, 0.00F);
        box(o, 3, 3.80F, 8.00F, 0.00F, 0.30F, 2.80F, 1.00F, 0.00F, 0.00F);
        box(o, 5, 0.00F, 9.00F, -2.75F, 1.00F, 2.60F, 0.30F, 0.00F, 0.00F);
        box(o, 0, 0.00F, -7.40F, -4.60F, 4.00F, 0.60F, 0.40F, 0.00F, 0.00F);
        box(o, 1, -4.60F, -3.20F, 6.20F, 0.80F, 2.50F, 0.80F, 0.30F, 0.35F);
        box(o, 1, 4.60F, -3.20F, 6.20F, 0.80F, 2.50F, 0.80F, 0.30F, -0.35F);
        return o;
    }

    /** Barra do sobretudo, presa às pernas. */
    private static List<Piece> tails() {
        List<Piece> o = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            int leg = side < 0 ? RLEG : LLEG;
            box(o, leg, side * 0.15F, 4, -2.4F, 4.6F, 9, 0.5F);
            box(o, leg, side * 0.15F, 4, 2.4F, 4.6F, 9, 0.5F);
            box(o, leg, side * 2.3F, 4, 0, 0.5F, 9, 4.8F);
        }
        return o;
    }

    private static List<Piece> hood() {
        List<Piece> o = new ArrayList<>();
        box(o, HEAD, 0, -8.7F, 0.3F, 9.4F, 1.4F, 9.4F);
        box(o, HEAD, 0, -4, 4.6F, 9.4F, 9.4F, 1);
        for (int s = -1; s <= 1; s += 2) box(o, HEAD, s * 4.6F, -4, 0.3F, 1, 9.4F, 9.4F);
        box(o, BODY, 0, 11, 3.4F, 10, 22, 0.8F, 0.14F, 0);
        return o;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing,
                       float limbSwingAmount, float partial, float age, float headYaw, float headPitch) {
        if (entity.isInvisible()) return;
        if (ArataItem.grade(entity) == 1) {
            draw(CACHE.computeIfAbsent("arata1_plate", k -> arata1_plate()), "textures/armor/plate.png", pose, buffers, light);
            draw(CACHE.computeIfAbsent("arata1_trim", k -> arata1_trim()), "textures/armor/trim.png", pose, buffers, light);
            draw(CACHE.computeIfAbsent("arata1_glow", k -> arata1_glow()), "textures/armor/glow.png", pose, buffers, 0xF000F0);
        }
        if (ArataItem.grade(entity) == 2) {
            draw(CACHE.computeIfAbsent("arata2_plate", k -> arata2_plate()), "textures/armor/plate.png", pose, buffers, light);
            draw(CACHE.computeIfAbsent("arata2_trim", k -> arata2_trim()), "textures/armor/trim.png", pose, buffers, light);
            draw(CACHE.computeIfAbsent("arata2_glow", k -> arata2_glow()), "textures/armor/glow.png", pose, buffers, 0xF000F0);
        }
        var chest = entity.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem();
        if (chest instanceof CoatItem) {
            draw(CACHE.computeIfAbsent("tails", k -> tails()), "textures/armor/coat.png", pose, buffers, light);
        }
        if (chest instanceof OutfitItem outfit && outfit.style == 4) {
            draw(CACHE.computeIfAbsent("hood", k -> hood()), "textures/armor/capa_capuz.png", pose, buffers, light);
        }
        int code = entity instanceof GhoulEntity ghoul ? ghoul.kagune()
                : ClientState.KAGUNE.getOrDefault(entity.getId(), -1);
        int level = code < 0 ? 0 : code >> 8 & 3;
        if (level == 0) return;
        Organ organ = Organ.byIndex(code & 15);
        draw(CACHE.computeIfAbsent(organ.name() + level, k -> kakuja(organ, level)),
                "textures/kagune/" + organ.name().toLowerCase(Locale.ROOT) + ".png", pose, buffers, light);
    }

    private void draw(List<Piece> pieces, String texture, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURES.computeIfAbsent(texture, t -> new ResourceLocation(Carmesim.ID, t))));
        M m = getParentModel();
        ModelPart[] parts = {m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (Piece piece : pieces) {
            pose.pushPose();
            parts[piece.part()].translateAndRotate(pose);
            piece.cube().render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
