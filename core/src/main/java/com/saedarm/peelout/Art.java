package com.saedarm.peelout;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.attributes.BlendingAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.FloatAttribute;
import com.badlogic.gdx.graphics.g3d.attributes.IntAttribute;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder.VertexInfo;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.ConeShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.CylinderShapeBuilder;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.SphereShapeBuilder;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

/**
 * Every model in the game, built from spheres, boxes, cylinders and cones with vertex colours.
 * Each model is ONE mesh part so it costs one draw call. Model space: +x forward, +y up, +z right.
 */
public final class Art implements Disposable {
    static final long ATTR = Usage.Position | Usage.Normal | Usage.ColorUnpacked;
    private final Array<Model> owned = new Array<>();
    private final ModelBuilder mb = new ModelBuilder();

    public final Model[] racers = new Model[Data.RACERS.length];
    private final Model[][] karts = new Model[Data.KARTS.length][Data.RACERS.length];
    public Model box, boxInner, banana, bomb, machete, coconut, beehive, bee, chicken, spores, fire, pedestal, shield;
    public Model flytrapBase, flytrapJaw, boulder, dino, log, rope, geyser, wave, rocket;

    public Art() {
        for (int i = 0; i < racers.length; i++) racers[i] = buildRacer(i);
        box = translucent(0xFFFFFF, 0.55f, b -> { b.setColor(c(0xFFFFFF)); box(b, 0, 0, 0, 1.6f, 1.6f, 1.6f); });
        boxInner = solid(b -> {
            col(b, 0xFFD23F); sph(b, 0, 0, 0, 0.7f, 0.7f, 0.7f, 10);
        });
        banana = solid(b -> {
            for (int i = 0; i < 5; i++) {
                float a = -0.9f + i * 0.45f;
                col(b, 0xFFE135); sph(b, (float) Math.sin(a) * 0.7f, 0.35f + (float) Math.cos(a) * 0.35f - 0.2f, 0, 0.42f, 0.42f, 0.42f, 8);
            }
            col(b, 0x5A3A1A); sph(b, -0.72f, 0.42f, 0, 0.18f, 0.18f, 0.18f, 6); sph(b, 0.72f, 0.42f, 0, 0.16f, 0.16f, 0.16f, 6);
        });
        bomb = solid(b -> {
            col(b, 0x22222A); sph(b, 0, 0, 0, 1.3f, 1.3f, 1.3f, 14);
            col(b, 0x777788); cyl(b, 0, 0.7f, 0, 0.35f, 0.25f, 0.35f, 8);
            col(b, 0xC8A060); cyl(b, 0.1f, 0.95f, 0, 0.08f, 0.35f, 0.08f, 5);
            col(b, 0xFF9A1F); sph(b, 0.15f, 1.18f, 0, 0.22f, 0.22f, 0.22f, 6);
            col(b, 0xFFFFFF); sph(b, 0.35f, 0.35f, -0.25f, 0.25f, 0.2f, 0.2f, 6);
        });
        machete = solid(b -> {
            col(b, 0xD9DDE3); box(b, 0.5f, 0, 0, 1.6f, 0.08f, 0.4f);
            col(b, 0xB7BCC4); box(b, 0.5f, 0, 0.12f, 1.5f, 0.1f, 0.12f);
            col(b, 0x6B3E1E); box(b, -0.5f, 0, 0, 0.6f, 0.16f, 0.22f);
        });
        coconut = solid(b -> {
            col(b, 0x6B4423); sph(b, 0, 0, 0, 1.1f, 1.1f, 1.1f, 12);
            col(b, 0x2B1A0D); sph(b, 0.5f, 0.15f, -0.15f, 0.15f, 0.15f, 0.15f, 5); sph(b, 0.5f, 0.15f, 0.15f, 0.15f, 0.15f, 0.15f, 5); sph(b, 0.52f, -0.12f, 0, 0.15f, 0.15f, 0.15f, 5);
        });
        beehive = solid(b -> {
            for (int i = 0; i < 4; i++) {
                float w = 1.5f - Math.abs(i - 1.3f) * 0.35f;
                col(b, i % 2 == 0 ? 0xF2B705 : 0xD99A04); sph(b, 0, i * 0.4f - 0.6f, 0, w, 0.55f, w, 12);
            }
            col(b, 0x3A2200); sph(b, 0.62f, -0.3f, 0, 0.12f, 0.3f, 0.3f, 8);
        });
        bee = solid(b -> {
            col(b, 0xFFD000); sph(b, 0, 0, 0, 0.5f, 0.35f, 0.35f, 6);
            col(b, 0x111111); box(b, 0, 0, 0, 0.12f, 0.37f, 0.37f);
            col(b, 0xFFFFFF); sph(b, 0, 0.25f, -0.15f, 0.25f, 0.08f, 0.2f, 5); sph(b, 0, 0.25f, 0.15f, 0.25f, 0.08f, 0.2f, 5);
        });
        chicken = solid(b -> {
            col(b, 0xFFE24D); sph(b, 0, 0, 0, 1.3f, 0.55f, 0.55f, 10);
            cyl(b, 0.75f, 0.35f, 0, 0.22f, 0.8f, 0.22f, 8);
            sph(b, 0.8f, 0.8f, 0, 0.45f, 0.45f, 0.45f, 8);
            col(b, 0xE8202A); sph(b, 0.8f, 1.08f, 0, 0.35f, 0.2f, 0.1f, 6);
            col(b, 0xFF8C00); cone(b, 1.1f, 0.78f, 0, 0.2f, 0.35f, 0.2f, 6, 0, 0, -90);
            col(b, 0x111111); sph(b, 0.95f, 0.88f, -0.18f, 0.08f, 0.08f, 0.08f, 4); sph(b, 0.95f, 0.88f, 0.18f, 0.08f, 0.08f, 0.08f, 4);
        });
        spores = translucent(0xB57BFF, 0.35f, b -> {
            col(b, 0xB57BFF); sph(b, 0, 0, 0, 1, 1, 1, 10);
        });
        fire = translucent(0xFF7A1A, 0.7f, b -> {
            col(b, 0xFF3B1F); cone(b, 0, 0.6f, 0, 1.6f, 1.6f, 1.6f, 8, 0, 0, 0);
            col(b, 0xFFB000); cone(b, 0.2f, 0.8f, 0.2f, 1.0f, 1.8f, 1.0f, 8, 0, 0, 0);
            col(b, 0xFFF06B); cone(b, -0.1f, 0.6f, -0.1f, 0.6f, 1.2f, 0.6f, 6, 0, 0, 0);
        });
        shield = translucent(0x9BE7FF, 0.35f, b -> { col(b, 0x9BE7FF); sph(b, 0, 0, 0, 1, 1, 1, 14); });
        flytrapBase = solid(b -> {
            col(b, 0x2E7D32); for (int l = 0; l < 5; l++) { float a = l * 72; sphR(b, (float) Math.cos(Math.toRadians(a)) * 1.2f, 0.25f, (float) Math.sin(Math.toRadians(a)) * 1.2f, 1.3f, 0.2f, 0.5f, 7, -a, 0); }
            col(b, 0x558B2F); cyl(b, 0, 1.0f, 0, 0.45f, 2.0f, 0.45f, 8);
            col(b, 0x8D6E63); cyl(b, 0, 0.15f, 0, 1.6f, 0.3f, 1.6f, 12);
        });
        flytrapJaw = solid(b -> { // hinge at origin, jaw sticks out along +x, opens upward when rotated about z
            col(b, 0x7CB342); sph(b, 1.25f, 0, 0, 1.35f, 0.5f, 1.25f, 12);
            col(b, 0xD32F2F); sph(b, 1.25f, -0.18f, 0, 1.2f, 0.32f, 1.1f, 12);
            col(b, 0xFFFFFF);
            for (int t = 0; t < 9; t++) { float a = (float) Math.toRadians(-80 + t * 20); cone(b, 1.25f + (float) Math.cos(a) * 1.25f, -0.35f, (float) Math.sin(a) * 1.15f, 0.14f, 0.45f, 0.14f, 4, 0, 0, 180); }
            col(b, 0xFFEB3B); sph(b, 1.9f, 0.4f, -0.45f, 0.22f, 0.22f, 0.22f, 6); sph(b, 1.9f, 0.4f, 0.45f, 0.22f, 0.22f, 0.22f, 6);
            col(b, 0x111111); sph(b, 2.05f, 0.42f, -0.45f, 0.1f, 0.12f, 0.1f, 4); sph(b, 2.05f, 0.42f, 0.45f, 0.1f, 0.12f, 0.1f, 4);
        });
        boulder = solid(b -> {
            col(b, 0x8D8D93); sph(b, 0, 0, 0, 2.3f, 2.2f, 2.25f, 9);
            col(b, 0x6D6D72); sph(b, 0.9f, 1.2f, 0.6f, 0.9f, 0.6f, 0.8f, 6); sph(b, -1.2f, -0.5f, -1.0f, 1.0f, 0.7f, 0.8f, 6);
            col(b, 0x558B2F); sph(b, -0.4f, 1.8f, -0.6f, 0.9f, 0.4f, 0.8f, 6); sph(b, 1.2f, -0.8f, 1.3f, 0.7f, 0.4f, 0.6f, 6);
            col(b, 0x4E342E); box(b, 1.9f, 0.4f, 0, 0.1f, 0.5f, 1.4f); box(b, 1.9f, -0.2f, 0, 0.1f, 0.3f, 0.9f);
        });
        dino = solid(b -> { // triceratops-ish, faces +x
            int body = 0x8D9440, belly = 0xD7CCA1;
            col(b, body); sph(b, 0, 2.2f, 0, 2.6f, 1.6f, 1.5f, 12);
            col(b, belly); sph(b, 0.3f, 1.7f, 0, 2.0f, 1.0f, 1.2f, 10);
            col(b, body); for (int lx = -1; lx <= 1; lx += 2) for (int lz = -1; lz <= 1; lz += 2) cyl(b, lx * 1.3f, 0.8f, lz * 0.85f, 0.65f, 1.7f, 0.65f, 7);
            cone(b, -2.6f, 2.3f, 0, 0.7f, 2.4f, 0.6f, 7, 0, 0, 90);
            col(b, 0xC0763A); sphR(b, 2.1f, 3.0f, 0, 0.35f, 1.6f, 1.8f, 12, 0, -20);
            col(b, body); sph(b, 2.9f, 2.4f, 0, 1.1f, 0.9f, 0.85f, 10);
            col(b, 0xF4EEDC); cone(b, 3.3f, 3.1f, -0.45f, 0.2f, 1.3f, 0.2f, 6, 0, 0, -60); cone(b, 3.3f, 3.1f, 0.45f, 0.2f, 1.3f, 0.2f, 6, 0, 0, -60); cone(b, 3.9f, 2.5f, 0, 0.15f, 0.7f, 0.15f, 5, 0, 0, -75);
            eye(b, 3.4f, 2.75f, -0.55f, 0.22f); eye(b, 3.4f, 2.75f, 0.55f, 0.22f);
            col(b, 0x3E2723); box(b, 3.85f, 2.1f, 0, 0.1f, 0.1f, 0.7f);
        });
        log = solid(b -> {
            col(b, 0x6D4C41); cylR(b, 0, 0, 0, 1.7f, 5.5f, 1.7f, 12, 0, 90, 0);
            col(b, 0xD7A86E); cylR(b, 2.76f, 0, 0, 1.5f, 0.04f, 1.5f, 12, 0, 90, 0); cylR(b, -2.76f, 0, 0, 1.5f, 0.04f, 1.5f, 12, 0, 90, 0);
            col(b, 0x4E342E); for (int i = 0; i < 4; i++) cylR(b, -2 + i * 1.33f, 0, 0, 1.75f, 0.15f, 1.75f, 12, 0, 90, 0);
            col(b, 0x43A047); sph(b, 0.8f, 0.85f, 0.3f, 0.5f, 0.3f, 0.4f, 6);
        });
        rope = solid(b -> { col(b, 0xC8A060); cyl(b, 0, 0.5f, 0, 0.18f, 1, 0.18f, 6); });
        geyser = translucent(0xFF6D00, 0.75f, b -> {
            col(b, 0xFF5722); cyl(b, 0, 0.5f, 0, 2.6f, 1, 2.6f, 12);
            col(b, 0xFFC107); cyl(b, 0, 0.5f, 0, 1.5f, 1.02f, 1.5f, 10);
        });
        wave = translucent(0x4FC3F7, 0.7f, b -> {
            col(b, 0x29B6F6); box(b, 0, 0.5f, 0, 1, 1, 1);
            col(b, 0xFFFFFF); for (int i = 0; i < 6; i++) sph(b, -0.42f + i * 0.17f, 1.0f, 0, 0.12f, 0.12f, 0.6f, 6);
        });
        rocket = solid(b -> {
            col(b, 0xFF7043); cylR(b, 0, 0, 0, 0.9f, 2.6f, 0.9f, 12, 0, 90, 0);
            col(b, 0xD32F2F); cone(b, 1.3f, 0, 0, 0.9f, 1.0f, 0.9f, 12, 0, 0, -90);
            col(b, 0xFFFFFF); cylR(b, 0.3f, 0, 0, 0.95f, 0.3f, 0.95f, 12, 0, 90, 0);
            col(b, 0x37474F); cylR(b, -1.45f, 0, 0, 0.7f, 0.3f, 0.7f, 10, 0, 90, 0);
            col(b, 0xD32F2F); boxR(b, -1.0f, 0.55f, 0, 0.7f, 0.5f, 0.06f, 0, 0, 0); boxR(b, -1.0f, -0.55f, 0, 0.7f, 0.5f, 0.06f, 0, 0, 0); boxR(b, -1.0f, 0, 0.55f, 0.7f, 0.06f, 0.5f, 0, 0, 0); boxR(b, -1.0f, 0, -0.55f, 0.7f, 0.06f, 0.5f, 0, 0, 0);
            col(b, 0x6B4423); sph(b, 0.4f, 0.55f, 0, 0.35f, 0.35f, 0.35f, 6);
        });
        pedestal = solid(b -> {
            col(b, 0x7A5230); cyl(b, 0, -0.3f, 0, 7, 0.6f, 7, 24);
            col(b, 0x5DBB4A); cyl(b, 0, 0.02f, 0, 6.6f, 0.06f, 6.6f, 24);
            for (int i = 0; i < 10; i++) { float a = i * 0.628f; col(b, i % 2 == 0 ? 0x3E9B3A : 0x6CCB50); sph(b, (float) Math.cos(a) * 6.2f, 0.4f, (float) Math.sin(a) * 6.2f, 1.2f, 1, 1.2f, 7); }
        });
    }

    public Model kart(int kart, int racer) {
        if (karts[kart][racer] == null) karts[kart][racer] = buildKart(kart, racer);
        return karts[kart][racer];
    }

    // ------------------------------------------------------------------ building helpers
    interface Fill { void build(MeshPartBuilder b); }
    private static final Matrix4 M = new Matrix4();
    private static final Color TMP = new Color();

    static Color c(int rgb) { return TMP.set(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, 1); }
    static void col(MeshPartBuilder b, int rgb) { b.setColor(c(rgb)); }

    Model solid(Fill f) {
        mb.begin();
        Material m = new Material(ColorAttribute.createDiffuse(Color.WHITE), ColorAttribute.createSpecular(0.35f, 0.35f, 0.35f, 1), FloatAttribute.createShininess(18));
        MeshPartBuilder b = mb.part("p", GL20.GL_TRIANGLES, ATTR, m);
        f.build(b);
        Model model = mb.end(); owned.add(model); return model;
    }
    Model translucent(int rgb, float alpha, Fill f) {
        mb.begin();
        Material m = new Material(ColorAttribute.createDiffuse(Color.WHITE), new BlendingAttribute(alpha), IntAttribute.createCullFace(GL20.GL_NONE));
        MeshPartBuilder b = mb.part("p", GL20.GL_TRIANGLES, ATTR, m);
        f.build(b);
        Model model = mb.end(); owned.add(model); return model;
    }

    static void sph(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz, int div) {
        b.setVertexTransform(M.setToTranslation(x, y, z).scale(sx, sy, sz));
        SphereShapeBuilder.build(b, 1, 1, 1, div, Math.max(4, div * 3 / 4));
    }
    static void sphR(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz, int div, float ry, float rz) {
        b.setVertexTransform(M.setToTranslation(x, y, z).rotate(Vector3.Y, ry).rotate(Vector3.Z, rz).scale(sx, sy, sz));
        SphereShapeBuilder.build(b, 1, 1, 1, div, Math.max(4, div * 3 / 4));
    }
    static void box(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz) {
        b.setVertexTransform(M.setToTranslation(x, y, z).scale(sx, sy, sz));
        BoxShapeBuilder.build(b, 1, 1, 1);
    }
    static void boxR(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz, float ry, float rz, float rx) {
        b.setVertexTransform(M.setToTranslation(x, y, z).rotate(Vector3.Y, ry).rotate(Vector3.Z, rz).rotate(Vector3.X, rx).scale(sx, sy, sz));
        BoxShapeBuilder.build(b, 1, 1, 1);
    }
    /** Cylinder along y (unless rotated). */
    static void cyl(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz, int div) {
        b.setVertexTransform(M.setToTranslation(x, y, z).scale(sx, sy, sz));
        CylinderShapeBuilder.build(b, 1, 1, 1, div);
    }
    static void cylR(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz, int div, float ry, float rz, float rx) {
        b.setVertexTransform(M.setToTranslation(x, y, z).rotate(Vector3.Y, ry).rotate(Vector3.Z, rz).rotate(Vector3.X, rx).scale(sx, sy, sz));
        CylinderShapeBuilder.build(b, 1, 1, 1, div);
    }
    /** Cone pointing +y, rotated by (ry, rz, rx) degrees. */
    static void cone(MeshPartBuilder b, float x, float y, float z, float sx, float sy, float sz, int div, float ry, float rx, float rz) {
        b.setVertexTransform(M.setToTranslation(x, y, z).rotate(Vector3.Y, ry).rotate(Vector3.X, rx).rotate(Vector3.Z, rz).scale(sx, sy, sz));
        ConeShapeBuilder.build(b, 1, 1, 1, div);
    }
    /** Cartoon eye looking +x: white ball, black pupil, white glint. */
    static void eye(MeshPartBuilder b, float x, float y, float z, float r) {
        col(b, 0xFFFFFF); sph(b, x, y, z, r * 0.8f, r * 1.1f, r * 0.9f, 10);
        col(b, 0x111111); sph(b, x + r * 0.32f, y, z, r * 0.4f, r * 0.62f, r * 0.5f, 8);
        col(b, 0xFFFFFF); sph(b, x + r * 0.55f, y + r * 0.22f, z - r * 0.12f, r * 0.14f, r * 0.14f, r * 0.14f, 4);
    }

    // ------------------------------------------------------------------ racers
    // Seated in the kart: hips at y ~0.9, head center ~2.0. Big heads, small bodies.
    private Model buildRacer(int i) {
        Data.Racer r = Data.RACERS[i];
        return solid(b -> {
            switch (i) {
                case 0: jaguar(b); break;
                case 1: trex(b); break;
                case 2: monkey(b); break;
                case 3: toucan(b); break;
                case 4: frog(b); break;
                case 5: sloth(b); break;
                case 6: tiki(b); break;
                case 7: shroom(b); break;
            }
        });
    }

    private void arms(MeshPartBuilder b, int color, float y, float len) {
        col(b, color);
        cylR(b, 0.45f, y, -0.5f, 0.2f, len, 0.2f, 6, 0, -70, 0);
        cylR(b, 0.45f, y, 0.5f, 0.2f, len, 0.2f, 6, 0, -70, 0);
        sph(b, 0.45f + len * 0.45f, y - 0.1f, -0.45f, 0.22f, 0.22f, 0.22f, 6);
        sph(b, 0.45f + len * 0.45f, y - 0.1f, 0.45f, 0.22f, 0.22f, 0.22f, 6);
    }

    private void jaguar(MeshPartBuilder b) {
        int o = 0xF5A623, dark = 0x3B2A14, cream = 0xFFF1D0;
        col(b, o); sph(b, 0, 1.1f, 0, 0.75f, 0.8f, 0.7f, 12);
        arms(b, o, 1.2f, 0.8f);
        col(b, o); sph(b, 0.05f, 2.05f, 0, 0.82f, 0.74f, 0.86f, 14);
        col(b, o); cone(b, -0.1f, 2.7f, -0.48f, 0.3f, 0.42f, 0.22f, 6, 0, -15, 0); cone(b, -0.1f, 2.7f, 0.48f, 0.3f, 0.42f, 0.22f, 6, 0, 15, 0);
        col(b, 0xFFB3C1); cone(b, -0.06f, 2.68f, -0.47f, 0.16f, 0.26f, 0.12f, 6, 0, -15, 0); cone(b, -0.06f, 2.68f, 0.47f, 0.16f, 0.26f, 0.12f, 6, 0, 15, 0);
        col(b, cream); sph(b, 0.65f, 1.85f, 0, 0.35f, 0.3f, 0.45f, 10);
        col(b, 0x2A1A10); sph(b, 0.95f, 1.98f, 0, 0.12f, 0.1f, 0.15f, 6);
        eye(b, 0.62f, 2.25f, -0.3f, 0.2f); eye(b, 0.62f, 2.25f, 0.3f, 0.2f);
        col(b, dark);
        float[][] spots = {{-0.3f, 2.5f, -0.35f}, {-0.4f, 2.3f, 0.45f}, {-0.6f, 2.0f, 0}, {0.1f, 2.65f, 0.1f}, {-0.2f, 1.3f, -0.6f}, {-0.3f, 1.1f, 0.6f}};
        for (float[] s : spots) sph(b, s[0], s[1], s[2], 0.14f, 0.12f, 0.14f, 6);
        col(b, o); cylR(b, -0.85f, 1.3f, 0, 0.14f, 1.0f, 0.14f, 6, 0, 50, 0);
        col(b, dark); sph(b, -1.25f, 1.7f, 0, 0.18f, 0.18f, 0.18f, 6);
        col(b, 0xFFFFFF); box(b, 0.84f, 1.72f, -0.08f, 0.06f, 0.12f, 0.08f); box(b, 0.84f, 1.72f, 0.08f, 0.06f, 0.12f, 0.08f);
    }

    private void trex(MeshPartBuilder b) {
        int g = 0x5DBB4A, belly = 0xF2E3B3, dk = 0x3F8A33;
        col(b, g); sph(b, -0.1f, 1.2f, 0, 0.85f, 0.95f, 0.8f, 12);
        col(b, belly); sph(b, 0.3f, 1.15f, 0, 0.55f, 0.7f, 0.6f, 10);
        // tiny arms
        col(b, g); cylR(b, 0.6f, 1.45f, -0.35f, 0.1f, 0.3f, 0.1f, 5, 0, -80, 0); cylR(b, 0.6f, 1.45f, 0.35f, 0.1f, 0.3f, 0.1f, 5, 0, -80, 0);
        // big head
        col(b, g); sph(b, 0.35f, 2.25f, 0, 1.05f, 0.7f, 0.75f, 14);
        col(b, g); sph(b, 0.75f, 1.95f, 0, 0.75f, 0.3f, 0.62f, 10);
        col(b, 0xFFFFFF);
        for (int t = 0; t < 5; t++) { cone(b, 0.45f + t * 0.17f, 2.0f, -0.48f + t * 0.05f, 0.06f, 0.14f, 0.06f, 4, 0, 180, 0); cone(b, 0.45f + t * 0.17f, 2.0f, 0.48f - t * 0.05f, 0.06f, 0.14f, 0.06f, 4, 0, 180, 0); }
        eye(b, 0.6f, 2.6f, -0.38f, 0.2f); eye(b, 0.6f, 2.6f, 0.38f, 0.2f);
        col(b, dk); box(b, 0.62f, 2.82f, -0.38f, 0.3f, 0.08f, 0.2f); box(b, 0.62f, 2.82f, 0.38f, 0.3f, 0.08f, 0.2f);
        col(b, 0x2A4A22); sph(b, 1.35f, 2.35f, -0.15f, 0.06f, 0.06f, 0.06f, 4); sph(b, 1.35f, 2.35f, 0.15f, 0.06f, 0.06f, 0.06f, 4);
        col(b, 0xFF8C42);
        for (int s = 0; s < 4; s++) cone(b, -0.4f - s * 0.25f, 2.6f - s * 0.35f, 0, 0.18f, 0.35f, 0.08f, 4, 0, 0, 30 + s * 10);
        col(b, g); cylR(b, -0.95f, 1.0f, 0, 0.3f, 0.9f, 0.3f, 8, 0, 70, 0);
    }

    private void monkey(MeshPartBuilder b) {
        int br = 0x8B5A2B, face = 0xF3D3A6;
        col(b, br); sph(b, 0, 1.1f, 0, 0.7f, 0.8f, 0.68f, 12);
        arms(b, br, 1.25f, 0.9f);
        col(b, br); sph(b, 0, 2.05f, 0, 0.8f, 0.75f, 0.8f, 14);
        col(b, br); sph(b, -0.05f, 2.15f, -0.82f, 0.18f, 0.38f, 0.38f, 10); sph(b, -0.05f, 2.15f, 0.82f, 0.18f, 0.38f, 0.38f, 10);
        col(b, face); sph(b, 0.0f, 2.15f, -0.85f, 0.12f, 0.26f, 0.26f, 8); sph(b, 0.0f, 2.15f, 0.85f, 0.12f, 0.26f, 0.26f, 8);
        col(b, face); sph(b, 0.45f, 2.1f, 0, 0.5f, 0.55f, 0.62f, 12);
        sph(b, 0.75f, 1.8f, 0, 0.35f, 0.25f, 0.42f, 10);
        eye(b, 0.78f, 2.28f, -0.22f, 0.18f); eye(b, 0.78f, 2.28f, 0.22f, 0.18f);
        col(b, 0x5A3418); sph(b, 1.05f, 1.92f, -0.08f, 0.04f, 0.05f, 0.05f, 4); sph(b, 1.05f, 1.92f, 0.08f, 0.04f, 0.05f, 0.05f, 4);
        col(b, 0x7A2A10); box(b, 1.03f, 1.72f, 0, 0.06f, 0.06f, 0.35f);
        col(b, br); cylR(b, -0.75f, 1.5f, 0, 0.1f, 1.2f, 0.1f, 6, 0, 30, 0); sph(b, -1.0f, 2.05f, 0, 0.2f, 0.2f, 0.2f, 6);
        // a banana tucked behind the ear
        col(b, 0xFFE135); sphR(b, -0.2f, 2.75f, 0.55f, 0.15f, 0.42f, 0.15f, 6, 0, 30);
    }

    private void toucan(MeshPartBuilder b) {
        int blk = 0x222233, wht = 0xF7F7F7, orange = 0xFF8A00;
        col(b, blk); sph(b, 0, 1.2f, 0, 0.72f, 0.95f, 0.7f, 12);
        col(b, wht); sph(b, 0.35f, 1.5f, 0, 0.45f, 0.55f, 0.55f, 10);
        col(b, blk); sphR(b, -0.05f, 1.3f, -0.68f, 0.6f, 0.3f, 0.15f, 8, 0, -20); sphR(b, -0.05f, 1.3f, 0.68f, 0.6f, 0.3f, 0.15f, 8, 0, -20);
        col(b, blk); sph(b, 0.05f, 2.2f, 0, 0.62f, 0.62f, 0.62f, 14);
        col(b, wht); sph(b, 0.3f, 2.15f, 0, 0.38f, 0.42f, 0.55f, 10);
        // the beak: enormous
        col(b, orange); sph(b, 1.15f, 2.15f, 0, 0.95f, 0.36f, 0.3f, 12);
        col(b, 0xFFD000); sph(b, 1.15f, 2.3f, 0, 0.85f, 0.18f, 0.26f, 10);
        col(b, 0x111111); sph(b, 2.05f, 2.05f, 0, 0.12f, 0.14f, 0.14f, 6);
        col(b, 0x5ED36B); sph(b, 0.45f, 2.3f, -0.3f, 0.15f, 0.2f, 0.12f, 8); sph(b, 0.45f, 2.3f, 0.3f, 0.15f, 0.2f, 0.12f, 8);
        eye(b, 0.48f, 2.3f, -0.33f, 0.14f); eye(b, 0.48f, 2.3f, 0.33f, 0.14f);
        // top hat + monocle
        col(b, 0x111111); cyl(b, -0.05f, 2.78f, 0, 0.9f, 0.08f, 0.9f, 16); cyl(b, -0.05f, 3.15f, 0, 0.55f, 0.7f, 0.55f, 16);
        col(b, 0xC0392B); cyl(b, -0.05f, 2.92f, 0, 0.57f, 0.12f, 0.57f, 16);
        col(b, 0xFFD700); cylR(b, 0.6f, 2.3f, 0.33f, 0.24f, 0.03f, 0.24f, 12, 0, 90, 0);
        col(b, blk); for (int f = -1; f <= 1; f++) sphR(b, -0.75f, 1.0f, f * 0.18f, 0.5f, 0.12f, 0.12f, 6, f * 10, 20);
    }

    private void frog(MeshPartBuilder b) {
        int g = 0x7ED957, belly = 0xFFE066;
        col(b, g); sph(b, 0, 1.05f, 0, 0.8f, 0.75f, 0.8f, 12);
        col(b, belly); sph(b, 0.4f, 1.0f, 0, 0.5f, 0.55f, 0.6f, 10);
        arms(b, g, 1.15f, 0.8f);
        col(b, g); sph(b, 0.15f, 1.9f, 0, 0.85f, 0.55f, 1.0f, 14);
        // eyes on top
        col(b, g); sph(b, 0.3f, 2.4f, -0.5f, 0.4f, 0.4f, 0.4f, 10); sph(b, 0.3f, 2.4f, 0.5f, 0.4f, 0.4f, 0.4f, 10);
        eye(b, 0.5f, 2.45f, -0.5f, 0.3f); eye(b, 0.5f, 2.45f, 0.5f, 0.3f);
        col(b, 0xE8506A); box(b, 0.92f, 1.78f, 0, 0.1f, 0.08f, 1.1f);
        col(b, 0xFF7FA0); sph(b, 0.98f, 1.7f, 0, 0.1f, 0.06f, 0.25f, 6);
        col(b, 0x3E9B3A); for (int s = 0; s < 6; s++) sph(b, -0.3f + (s % 3) * 0.3f, 2.2f + (s / 3) * 0.1f, -0.3f + (s % 2) * 0.6f, 0.1f, 0.06f, 0.1f, 5);
        col(b, 0xFFFFFF); sph(b, 0.6f, 1.95f, -0.75f, 0.1f, 0.1f, 0.1f, 4);
    }

    private void sloth(MeshPartBuilder b) {
        int fur = 0xA08C6E, face = 0xE8DCC4, dk = 0x5A4A3A;
        col(b, fur); sph(b, 0, 1.1f, 0, 0.78f, 0.82f, 0.75f, 12);
        arms(b, fur, 1.3f, 1.1f);
        col(b, 0xEDE5D0); for (int c = 0; c < 3; c++) { cone(b, 0.95f, 1.18f, -0.5f + c * 0.06f, 0.05f, 0.25f, 0.05f, 4, 0, 0, -100); cone(b, 0.95f, 1.18f, 0.5f - c * 0.06f, 0.05f, 0.25f, 0.05f, 4, 0, 0, -100); }
        col(b, fur); sph(b, 0.05f, 2.05f, 0, 0.75f, 0.72f, 0.75f, 14);
        col(b, face); sph(b, 0.4f, 2.0f, 0, 0.45f, 0.5f, 0.62f, 12);
        col(b, dk); sphR(b, 0.65f, 2.1f, -0.3f, 0.12f, 0.16f, 0.3f, 8, 30, 0); sphR(b, 0.65f, 2.1f, 0.3f, 0.12f, 0.16f, 0.3f, 8, -30, 0);
        eye(b, 0.74f, 2.12f, -0.27f, 0.13f); eye(b, 0.74f, 2.12f, 0.27f, 0.13f);
        // sleepy lids
        col(b, fur); sph(b, 0.76f, 2.2f, -0.27f, 0.12f, 0.08f, 0.13f, 6); sph(b, 0.76f, 2.2f, 0.27f, 0.12f, 0.08f, 0.13f, 6);
        col(b, 0x2B2B2B); box(b, 0.86f, 2.13f, -0.27f, 0.03f, 0.03f, 0.3f); box(b, 0.86f, 2.13f, 0.27f, 0.03f, 0.03f, 0.3f); box(b, 0.86f, 2.14f, 0, 0.03f, 0.03f, 0.25f);
        col(b, 0x3A2A20); sph(b, 0.85f, 1.92f, 0, 0.09f, 0.07f, 0.12f, 6);
        col(b, 0x7A3A2A); box(b, 0.82f, 1.75f, 0, 0.05f, 0.04f, 0.25f);
        // doctor's head mirror
        col(b, 0xDDDDDD); cylR(b, 0.4f, 2.6f, 0, 0.2f, 0.04f, 0.2f, 12, 0, 70, 0);
        col(b, 0x444444); box(b, 0.0f, 2.55f, 0, 0.9f, 0.08f, 1.55f);
    }

    private void tiki(MeshPartBuilder b) {
        int wood = 0xB5651D, dk = 0x6B3A12, red = 0xFF3B1F;
        col(b, 0x4CAF50); for (int l = 0; l < 10; l++) { float a = l * 0.628f; boxR(b, (float) Math.cos(a) * 0.55f, 0.9f, (float) Math.sin(a) * 0.55f, 0.18f, 0.7f, 0.35f, -l * 36f, 0, 0); }
        col(b, wood); box(b, 0, 2.0f, 0, 1.2f, 2.0f, 1.25f);
        col(b, dk); box(b, 0, 2.9f, 0, 1.3f, 0.15f, 1.35f); box(b, 0, 1.05f, 0, 1.3f, 0.15f, 1.35f);
        // carved face
        col(b, 0x2A1505); box(b, 0.6f, 2.35f, -0.3f, 0.05f, 0.35f, 0.3f); box(b, 0.6f, 2.35f, 0.3f, 0.05f, 0.35f, 0.3f);
        col(b, 0xFFE066); box(b, 0.62f, 2.32f, -0.3f, 0.05f, 0.15f, 0.12f); box(b, 0.62f, 2.32f, 0.3f, 0.05f, 0.15f, 0.12f);
        col(b, dk); box(b, 0.65f, 2.0f, 0, 0.2f, 0.35f, 0.18f);
        col(b, 0x2A1505); box(b, 0.6f, 1.55f, 0, 0.05f, 0.35f, 0.85f);
        col(b, 0xFFFFFF); for (int t = 0; t < 4; t++) box(b, 0.63f, 1.62f, -0.3f + t * 0.2f, 0.05f, 0.14f, 0.13f);
        // flame hair
        col(b, red); cone(b, 0, 3.4f, 0, 0.55f, 0.9f, 0.55f, 8, 0, 0, 0);
        col(b, 0xFF9500); cone(b, 0.1f, 3.35f, -0.3f, 0.35f, 0.7f, 0.35f, 6, 0, -15, 0); cone(b, 0.1f, 3.35f, 0.3f, 0.35f, 0.7f, 0.35f, 6, 0, 15, 0);
        col(b, 0xFFE34D); cone(b, 0.2f, 3.3f, 0, 0.22f, 0.5f, 0.22f, 6, 0, 0, 0);
        col(b, wood); arms(b, wood, 1.5f, 0.8f);
    }

    private void shroom(MeshPartBuilder b) {
        int stem = 0xFFF4E0, cap = 0xE84A5F;
        col(b, stem); sph(b, 0, 1.2f, 0, 0.65f, 1.0f, 0.65f, 12);
        arms(b, stem, 1.3f, 0.8f);
        col(b, 0x5A3A2A); box(b, 0.1f, 0.85f, 0, 1.2f, 0.25f, 1.25f);
        eye(b, 0.55f, 1.65f, -0.22f, 0.17f); eye(b, 0.55f, 1.65f, 0.22f, 0.17f);
        col(b, 0xFF9AA8); sph(b, 0.55f, 1.42f, -0.4f, 0.06f, 0.08f, 0.12f, 5); sph(b, 0.55f, 1.42f, 0.4f, 0.06f, 0.08f, 0.12f, 5);
        col(b, 0x3A1A10); box(b, 0.62f, 1.35f, 0, 0.05f, 0.06f, 0.25f);
        col(b, cap); sph(b, 0, 2.3f, 0, 1.35f, 0.85f, 1.35f, 16);
        col(b, stem); sph(b, 0, 1.95f, 0, 1.2f, 0.25f, 1.2f, 14);
        col(b, 0xFFFFFF);
        float[][] dots = {{0.6f, 2.75f, 0}, {-0.2f, 3.05f, 0.4f}, {0.1f, 2.6f, -0.95f}, {-0.6f, 2.6f, -0.6f}, {0.2f, 2.65f, 0.95f}, {-0.9f, 2.5f, 0.5f}, {0.9f, 2.35f, 0.6f}, {0.85f, 2.4f, -0.6f}};
        for (float[] d : dots) sph(b, d[0], d[1], d[2], 0.28f, 0.2f, 0.28f, 8);
    }

    // ------------------------------------------------------------------ karts
    private void wheel(MeshPartBuilder b, float x, float z, float r, float w, int hub) {
        col(b, 0x1E1E22); cylR(b, x, r, z, r * 2, w, r * 2, 14, 0, 0, 90);
        col(b, hub); cylR(b, x, r, z + Math.signum(z) * w * 0.3f, r * 1.0f, w * 0.5f, r * 1.0f, 10, 0, 0, 90);
        col(b, 0xFFFFFF); cylR(b, x, r, z + Math.signum(z) * w * 0.5f, r * 0.4f, 0.04f, r * 0.4f, 8, 0, 0, 90);
    }
    private void wheels4(MeshPartBuilder b, int hub, float fr, float rr, float base) {
        wheel(b, 1.2f, -base, fr, 0.5f, hub); wheel(b, 1.2f, base, fr, 0.5f, hub);
        wheel(b, -1.2f, -base - 0.05f, rr, 0.65f, hub); wheel(b, -1.2f, base + 0.05f, rr, 0.65f, hub);
    }
    private void steeringWheel(MeshPartBuilder b, float x, float y) {
        col(b, 0x333333); cylR(b, x - 0.15f, y - 0.25f, 0, 0.08f, 0.6f, 0.08f, 6, 0, 50, 0);
        col(b, 0x222222); cylR(b, x, y, 0, 0.55f, 0.07f, 0.55f, 12, 0, 60, 0);
    }

    private Model buildKart(int k, int ri) {
        Data.Racer r = Data.RACERS[ri];
        int acc = r.color, acc2 = r.color2;
        return solid(b -> {
            switch (k) {
                case 0: { // Log Rider
                    col(b, 0x8B5A2B); cylR(b, 0, 0.75f, 0, 1.25f, 3.2f, 1.25f, 14, 0, 90, 0);
                    col(b, 0xD9A066); cylR(b, 1.61f, 0.75f, 0, 1.1f, 0.04f, 1.1f, 14, 0, 90, 0); cylR(b, -1.61f, 0.75f, 0, 1.1f, 0.04f, 1.1f, 14, 0, 90, 0);
                    col(b, 0xB07840); cylR(b, 1.63f, 0.75f, 0, 0.6f, 0.04f, 0.6f, 12, 0, 90, 0);
                    col(b, 0x6B4423); for (int i = 0; i < 4; i++) cylR(b, -1.2f + i * 0.8f, 0.75f, 0, 1.3f, 0.12f, 1.3f, 14, 0, 90, 0);
                    col(b, acc); box(b, -0.35f, 1.35f, 0, 1.0f, 0.3f, 1.0f);
                    col(b, 0x4CAF50); sph(b, 1.2f, 1.45f, 0.4f, 0.3f, 0.2f, 0.45f, 6); cone(b, 1.0f, 1.6f, -0.4f, 0.1f, 0.4f, 0.1f, 4, 0, 0, -30);
                    steeringWheel(b, 0.85f, 1.65f);
                    wheels4(b, acc, 0.45f, 0.55f, 1.15f);
                    break;
                }
                case 1: { // Coconut Buggy
                    col(b, 0x6B4423); sph(b, 0, 0.8f, 0, 2.0f, 0.75f, 1.35f, 16);
                    col(b, 0xFFF8EE); sph(b, 0, 1.05f, 0, 1.7f, 0.35f, 1.15f, 14);
                    col(b, 0x4A2E15); for (int i = 0; i < 6; i++) boxR(b, -1.2f + i * 0.5f, 0.5f, 0, 0.06f, 0.5f, 2.62f, 0, 0, 0);
                    col(b, acc); box(b, -0.4f, 1.3f, 0, 0.9f, 0.35f, 0.9f);
                    col(b, 0xCCCCCC); cylR(b, -0.9f, 1.95f, 0, 0.1f, 1.8f, 0.1f, 6, 0, 0, 90); cyl(b, -0.9f, 1.5f, -0.9f, 0.1f, 0.9f, 0.1f, 6); cyl(b, -0.9f, 1.5f, 0.9f, 0.1f, 0.9f, 0.1f, 6);
                    col(b, 0x3E9B3A); sphR(b, -1.3f, 2.2f, 0, 0.8f, 0.08f, 0.35f, 8, 0, 25); sphR(b, -1.3f, 2.2f, 0.3f, 0.7f, 0.08f, 0.3f, 8, 40, 20);
                    steeringWheel(b, 0.75f, 1.55f);
                    wheels4(b, acc, 0.5f, 0.6f, 1.25f);
                    break;
                }
                case 2: { // Bone Rocket
                    col(b, 0xF4EEDC); cylR(b, 0, 0.75f, 0, 0.22f, 4.2f, 0.22f, 8, 0, 90, 0);
                    for (int i = 0; i < 5; i++) { float x = -1.2f + i * 0.55f; cylR(b, x, 0.85f, -0.45f, 0.12f, 0.95f, 0.12f, 6, 0, 0, 60); cylR(b, x, 0.85f, 0.45f, 0.12f, 0.95f, 0.12f, 6, 0, 0, -60); }
                    // skull nose
                    sph(b, 2.1f, 0.85f, 0, 0.7f, 0.55f, 0.6f, 12);
                    col(b, 0x222222); sph(b, 2.45f, 1.0f, -0.25f, 0.15f, 0.15f, 0.15f, 6); sph(b, 2.45f, 1.0f, 0.25f, 0.15f, 0.15f, 0.15f, 6);
                    col(b, 0xFFFFFF); for (int t = 0; t < 4; t++) cone(b, 2.55f, 0.6f, -0.22f + t * 0.15f, 0.06f, 0.15f, 0.06f, 4, 0, 180, 0);
                    col(b, acc); box(b, -0.4f, 1.2f, 0, 1.0f, 0.3f, 0.9f);
                    col(b, 0x777788); cylR(b, -2.1f, 1.0f, -0.4f, 0.35f, 0.8f, 0.35f, 10, 0, 90, 0); cylR(b, -2.1f, 1.0f, 0.4f, 0.35f, 0.8f, 0.35f, 10, 0, 90, 0);
                    col(b, 0xFF7A1A); cone(b, -2.6f, 1.0f, -0.4f, 0.3f, 0.5f, 0.3f, 8, 0, 0, 90); cone(b, -2.6f, 1.0f, 0.4f, 0.3f, 0.5f, 0.3f, 8, 0, 0, 90);
                    steeringWheel(b, 0.75f, 1.5f);
                    wheel(b, 1.5f, -0.75f, 0.38f, 0.35f, acc); wheel(b, 1.5f, 0.75f, 0.38f, 0.35f, acc);
                    wheel(b, -1.3f, -1.2f, 0.75f, 0.8f, acc); wheel(b, -1.3f, 1.2f, 0.75f, 0.8f, acc);
                    break;
                }
                case 3: { // Leaf Glider
                    col(b, 0x3FAE49); sph(b, 0.1f, 0.7f, 0, 2.4f, 0.22f, 1.5f, 16);
                    col(b, 0x2E7D32); box(b, 0.1f, 0.85f, 0, 4.4f, 0.06f, 0.1f);
                    for (int i = 0; i < 4; i++) { boxR(b, -1 + i * 0.7f, 0.84f, -0.5f, 0.05f, 0.05f, 1.0f, 40, 0, 0); boxR(b, -1 + i * 0.7f, 0.84f, 0.5f, 0.05f, 0.05f, 1.0f, -40, 0, 0); }
                    col(b, 0xFF6FB5); for (int p = 0; p < 5; p++) { float a = p * 1.256f; sph(b, 2.1f + (float) Math.cos(a) * 0.25f, 1.0f, (float) Math.sin(a) * 0.25f, 0.22f, 0.12f, 0.22f, 6); }
                    col(b, 0xFFE135); sph(b, 2.1f, 1.05f, 0, 0.14f, 0.14f, 0.14f, 6);
                    col(b, acc); box(b, -0.3f, 1.1f, 0, 0.9f, 0.3f, 0.9f);
                    col(b, 0x8BC34A); cylR(b, -2.3f, 1.3f, 0, 0.08f, 1.2f, 0.08f, 5, 0, 30, 0);
                    steeringWheel(b, 0.8f, 1.45f);
                    wheels4(b, acc, 0.4f, 0.45f, 1.2f);
                    break;
                }
                case 4: { // Stone Roller
                    col(b, 0x8E8E93); box(b, 0, 0.95f, 0, 3.4f, 1.0f, 2.2f);
                    col(b, 0x77777C); sph(b, 1.6f, 0.95f, 0, 0.6f, 0.55f, 1.15f, 10); sph(b, -1.6f, 1.0f, 0, 0.55f, 0.6f, 1.1f, 10);
                    col(b, 0x6A6A70); sph(b, 0.4f, 1.45f, -0.9f, 0.4f, 0.2f, 0.3f, 6); sph(b, -0.8f, 1.45f, 0.85f, 0.35f, 0.2f, 0.3f, 6);
                    col(b, 0x5DBB4A); sph(b, -1.0f, 1.5f, -0.8f, 0.4f, 0.12f, 0.3f, 6);
                    col(b, acc); box(b, -0.4f, 1.6f, 0, 1.0f, 0.3f, 1.0f);
                    steeringWheel(b, 0.8f, 1.95f);
                    col(b, 0x5A5A60);
                    float[][] w = {{1.3f, -1.25f}, {1.3f, 1.25f}, {-1.3f, -1.3f}, {-1.3f, 1.3f}};
                    for (float[] p : w) { cylR(b, p[0], 0.6f, p[1], 1.25f, 0.5f, 1.25f, 10, 0, 0, 90); }
                    col(b, acc2); for (float[] p : w) cylR(b, p[0], 0.6f, p[1] + Math.signum(p[1]) * 0.26f, 0.5f, 0.04f, 0.5f, 8, 0, 0, 90);
                    break;
                }
                case 5: { // Drift Canoe
                    col(b, 0xC0392B); sph(b, 0, 0.75f, 0, 2.8f, 0.5f, 1.05f, 16);
                    col(b, 0x7B241C); sph(b, 0, 0.98f, 0, 2.5f, 0.2f, 0.85f, 14);
                    col(b, 0xFFE0B2); box(b, 0, 0.62f, 0, 5.0f, 0.1f, 1.95f);
                    col(b, 0xF4D03F); box(b, 1.6f, 0.62f, 0, 0.4f, 0.12f, 2.0f); box(b, -1.6f, 0.62f, 0, 0.4f, 0.12f, 2.0f);
                    col(b, acc); box(b, -0.35f, 1.15f, 0, 0.9f, 0.3f, 0.9f);
                    col(b, 0xA0522D); cylR(b, -0.2f, 1.3f, 0, 0.08f, 3.4f, 0.08f, 6, 0, 0, 90);
                    col(b, 0xD2691E); box(b, -0.2f, 1.3f, -1.75f, 0.5f, 0.06f, 0.4f); box(b, -0.2f, 1.3f, 1.75f, 0.5f, 0.06f, 0.4f);
                    steeringWheel(b, 0.8f, 1.5f);
                    // skates instead of wheels
                    col(b, 0xDDE3EA); box(b, 0, 0.15f, -0.75f, 4.4f, 0.12f, 0.12f); box(b, 0, 0.15f, 0.75f, 4.4f, 0.12f, 0.12f);
                    col(b, 0x555555); for (int i = -1; i <= 1; i += 2) { box(b, i * 1.2f, 0.35f, -0.75f, 0.15f, 0.4f, 0.1f); box(b, i * 1.2f, 0.35f, 0.75f, 0.15f, 0.4f, 0.1f); }
                    break;
                }
            }
        });
    }

    // ------------------------------------------------------------------ track + world
    public static final class Theme {
        public int sky, ground, grass, road, road2, curbA, curbB, wall, wallTop, fog;
        Theme(int sky, int ground, int grass, int road, int road2, int curbA, int curbB, int wall, int wallTop) {
            this.sky = sky; this.ground = ground; this.grass = grass; this.road = road; this.road2 = road2;
            this.curbA = curbA; this.curbB = curbB; this.wall = wall; this.wallTop = wallTop; this.fog = sky;
        }
    }
    public static Theme theme(int t) {
        switch (t) {
            case Data.THEME_MARSH: return new Theme(0x9FD3C7, 0x4E6B3A, 0x5E7B3A, 0x8D6E4E, 0x7D5E3E, 0xE53935, 0xFFFFFF, 0x3E5B2A, 0x6B8E23);
            case Data.THEME_TEMPLE: return new Theme(0xF6D7A7, 0x6B8E3A, 0x7CA23F, 0xA69C8C, 0x968C7C, 0xFFC107, 0x5D4037, 0x8A7F6E, 0x6E6455);
            case Data.THEME_VOLCANO: return new Theme(0xF2A07B, 0x3A2A2A, 0xFF5722, 0x4A3F3F, 0x3E3434, 0xFFEB3B, 0x212121, 0x2B2020, 0xFF7043);
            case Data.THEME_WATERFALL: return new Theme(0x8FD6FF, 0x3D8B5A, 0x58B36B, 0xC9A86A, 0xB9985A, 0x1E88E5, 0xFFFFFF, 0x2F7A4A, 0x7FD38A);
            case Data.THEME_CANOPY: return new Theme(0xB8F0FF, 0x2E7D32, 0x66BB6A, 0xA1887F, 0x8D6E63, 0xFF7043, 0xFFF59D, 0x1B5E20, 0x9CCC65);
            case Data.THEME_BONES: return new Theme(0xFFD59E, 0xC9A46B, 0xD8B97F, 0x8D7B68, 0x7D6B58, 0xF4EEDC, 0x8D6E63, 0xA9825A, 0xC69C6D);
            case Data.THEME_BEACH: return new Theme(0x7FE3FF, 0xF3DFA2, 0xF7E7B4, 0x9E9E9E, 0x8E8E8E, 0x00BCD4, 0xFFFFFF, 0xD7B98A, 0x81C784);
            default: return new Theme(0x9EE6FF, 0x3E9B3A, 0x5DBB4A, 0xC49A6C, 0xB48A5C, 0xE53935, 0xFFFFFF, 0x2E7D32, 0x66BB6A);
        }
    }

    /** One chunk of baked world geometry with its bounds for culling. */
    public static final class Chunk { public Model model; public final Vector3 center = new Vector3(); public float radius; }

    /** Bakes road, curbs, walls, pads, mud and scenery into chunks of ~60 samples each. */
    public Array<Chunk> buildWorld(Track t) {
        Theme th = theme(t.def.theme);
        Array<Chunk> out = new Array<>();
        int per = 40;
        for (int start = 0; start < t.n; start += per) {
            int end = Math.min(t.n, start + per);
            final int s0 = start, s1 = end;
            Chunk ch = new Chunk();
            float minx = 1e9f, maxx = -1e9f, minz = 1e9f, maxz = -1e9f;
            for (int i = s0; i <= s1; i++) { int j = t.wrapIdx(i); minx = Math.min(minx, t.x[j]); maxx = Math.max(maxx, t.x[j]); minz = Math.min(minz, t.z[j]); maxz = Math.max(maxz, t.z[j]); }
            ch.center.set((minx + maxx) / 2, 0, (minz + maxz) / 2);
            ch.radius = (float) Math.hypot(maxx - minx, maxz - minz) / 2 + t.wallLat + 40;
            mb.begin();
            Material m = new Material(ColorAttribute.createDiffuse(Color.WHITE), IntAttribute.createCullFace(GL20.GL_NONE));
            MeshPartBuilder b = mb.part("road", GL20.GL_TRIANGLES, ATTR, m);
            b.setVertexTransform(M.idt());
            for (int i = s0; i < s1; i++) roadSlice(b, t, th, i);
            // pads / mud whose start lies in this chunk
            for (Track.Pad p : t.boostPads) if (t.idxAt(p.s) >= s0 && t.idxAt(p.s) < s1) pad(b, t, p, true);
            for (Track.Pad p : t.mudPits) if (t.idxAt(p.s) >= s0 && t.idxAt(p.s) < s1) pad(b, t, p, false);
            for (Track.Pad p : t.ramps) if (t.idxAt(p.s) >= s0 && t.idxAt(p.s) < s1) ramp(b, t, p, th);
            for (Track.Obstacle o : t.obstacles) if (t.idxAt(o.s) >= s0 && t.idxAt(o.s) < s1) obstacleStatic(b, t, o);
            // decor nearest to this chunk
            int count = 0;
            for (Track.Decor d : t.decor) {
                int ni = t.nearest(d.x, d.z, -1);
                if (ni < s0 || ni >= s1) continue;
                if (++count % 25 == 0) { b = mb.part("decor" + count, GL20.GL_TRIANGLES, ATTR, m); }
                decor(b, d, th, t.def.theme);
                ch.radius = Math.max(ch.radius, (float) Math.hypot(d.x - ch.center.x, d.z - ch.center.z) + 12);
            }
            ch.model = mb.end(); owned.add(ch.model);
            out.add(ch);
        }
        return out;
    }

    private static final VertexInfo V1 = new VertexInfo(), V2 = new VertexInfo(), V3 = new VertexInfo(), V4 = new VertexInfo();
    private static void quad(MeshPartBuilder b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int rgb) {
        b.setColor(Color.WHITE);
        Color c = c(rgb);
        // normal from (b-a) x (d-a)
        float ux = bx - ax, uy = by - ay, uz = bz - az, vx = dx - ax, vy = dy - ay, vz = dz - az;
        float nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); if (l == 0) l = 1;
        nx /= l; ny /= l; nz /= l;
        if (ny < -0.01f || (Math.abs(ny) < 0.01f && false)) { nx = -nx; ny = -ny; nz = -nz; }
        V1.set(null, null, null, null).setPos(ax, ay, az).setNor(nx, ny, nz).setCol(c);
        V2.set(null, null, null, null).setPos(bx, by, bz).setNor(nx, ny, nz).setCol(c);
        V3.set(null, null, null, null).setPos(cx, cy, cz).setNor(nx, ny, nz).setCol(c);
        V4.set(null, null, null, null).setPos(dx, dy, dz).setNor(nx, ny, nz).setCol(c);
        b.rect(V1, V2, V3, V4);
    }

    /** Draws a strip between lateral offsets la..lb from sample i to i+1 at height y. */
    private static void strip(MeshPartBuilder b, Track t, int i, float la, float lb, float y, int rgb) {
        int j = t.wrapIdx(i + 1);
        float ax = t.x[i] + t.rx(i) * la, az = t.z[i] + t.rz(i) * la;
        float bx = t.x[i] + t.rx(i) * lb, bz = t.z[i] + t.rz(i) * lb;
        float cx = t.x[j] + t.rx(j) * lb, cz = t.z[j] + t.rz(j) * lb;
        float dx = t.x[j] + t.rx(j) * la, dz = t.z[j] + t.rz(j) * la;
        // counter-clockwise seen from above
        quad(b, ax, y, az, bx, y, bz, cx, y, cz, dx, y, dz, rgb);
    }

    private void roadSlice(MeshPartBuilder b, Track t, Theme th, int i) {
        float w = t.width;
        boolean stripe = (i / 2) % 2 == 0;
        boolean start = i < 3;
        if (start) {
            int cells = 8; float cw = 2 * w / cells;
            for (int c = 0; c < cells; c++) strip(b, t, i, -w + c * cw, -w + (c + 1) * cw, 0.03f, ((c + i) % 2 == 0) ? 0x111111 : 0xFFFFFF);
        } else {
            strip(b, t, i, -w, w, 0.02f, stripe ? th.road : th.road2);
            if ((i / 3) % 2 == 0) strip(b, t, i, -0.25f, 0.25f, 0.03f, 0xF5F5F5);
        }
        int curb = (i / 2) % 2 == 0 ? th.curbA : th.curbB;
        strip(b, t, i, -w - 1.2f, -w, 0.04f, curb);
        strip(b, t, i, w, w + 1.2f, 0.04f, curb);
        // off-road band
        strip(b, t, i, -t.wallLat, -w - 1.2f, 0.01f, th.grass);
        strip(b, t, i, w + 1.2f, t.wallLat, 0.01f, th.grass);
        // outer ground skirt so there are no gaps out to the scenery
        strip(b, t, i, -t.wallLat - 40, -t.wallLat, 0.0f, th.ground);
        strip(b, t, i, t.wallLat, t.wallLat + 40, 0.0f, th.ground);
        // walls: a low hedge/stone lip on both sides
        int j = t.wrapIdx(i + 1);
        for (int side = -1; side <= 1; side += 2) {
            float L = t.wallLat * side, L2 = (t.wallLat + 1.6f) * side, h = 1.3f;
            float ax = t.x[i] + t.rx(i) * L, az = t.z[i] + t.rz(i) * L, bx = t.x[j] + t.rx(j) * L, bz = t.z[j] + t.rz(j) * L;
            float cx = t.x[i] + t.rx(i) * L2, cz = t.z[i] + t.rz(i) * L2, dx = t.x[j] + t.rx(j) * L2, dz = t.z[j] + t.rz(j) * L2;
            int wc = (i % 4 < 2) ? th.wall : shade(th.wall, 0.9f);
            // inner face (vertical)
            if (side > 0) quad(b, ax, 0, az, ax, h, az, bx, h, bz, bx, 0, bz, wc);
            else quad(b, bx, 0, bz, bx, h, bz, ax, h, az, ax, 0, az, wc);
            // top
            if (side > 0) quad(b, ax, h, az, cx, h, cz, dx, h, dz, bx, h, bz, th.wallTop);
            else quad(b, bx, h, bz, dx, h, dz, cx, h, cz, ax, h, az, th.wallTop);
        }
        // hedge blobs on top of walls for a bushy look on green themes
        if (i % 3 == 0 && (t.def.theme == Data.THEME_JUNGLE || t.def.theme == Data.THEME_CANOPY || t.def.theme == Data.THEME_WATERFALL || t.def.theme == Data.THEME_MARSH)) {
            for (int side = -1; side <= 1; side += 2) {
                float L = (t.wallLat + 0.8f) * side;
                col(b, (i % 2 == 0) ? th.wallTop : shade(th.wallTop, 0.85f));
                sph(b, t.x[i] + t.rx(i) * L, 1.5f, t.z[i] + t.rz(i) * L, 1.6f, 1.0f, 1.6f, 6);
                b.setVertexTransform(M.idt());
            }
        } else if (i % 4 == 0 && t.def.theme == Data.THEME_VOLCANO) {
            for (int side = -1; side <= 1; side += 2) {
                float L = (t.wallLat + 0.8f) * side;
                col(b, 0xFF6D00); sph(b, t.x[i] + t.rx(i) * L, 1.35f, t.z[i] + t.rz(i) * L, 0.6f, 0.2f, 0.6f, 6);
                b.setVertexTransform(M.idt());
            }
        }
    }

    private void pad(MeshPartBuilder b, Track t, Track.Pad p, boolean boost) {
        int steps = Math.max(2, (int) (p.len / t.step()));
        int i0 = t.idxAt(p.s);
        for (int k = 0; k < steps; k++) {
            int i = t.wrapIdx(i0 + k);
            int color = boost ? ((k % 2 == 0) ? 0xFFEB3B : 0xFF9800) : ((k % 2 == 0) ? 0x5D4037 : 0x4E342E);
            float half = boost ? p.halfW : p.halfW * (0.6f + 0.4f * (float) Math.sin(Math.PI * (k + 0.5f) / steps));
            strip(b, t, i, p.lat - half, p.lat + half, boost ? 0.05f : 0.045f, color);
            if (boost && k % 2 == 0) {
                // chevron arrows
                int j = t.wrapIdx(i + 1);
                float cx = t.x[j] + t.rx(j) * p.lat, cz = t.z[j] + t.rz(j) * p.lat;
                float lx = t.x[i] + t.rx(i) * (p.lat - half * 0.8f), lz = t.z[i] + t.rz(i) * (p.lat - half * 0.8f);
                float rx = t.x[i] + t.rx(i) * (p.lat + half * 0.8f), rz = t.z[i] + t.rz(i) * (p.lat + half * 0.8f);
                b.setColor(Color.WHITE);
                Color c = c(0xFFFFFF);
                V1.set(null, null, null, null).setPos(lx, 0.07f, lz).setNor(0, 1, 0).setCol(c);
                V2.set(null, null, null, null).setPos(cx, 0.07f, cz).setNor(0, 1, 0).setCol(c);
                V3.set(null, null, null, null).setPos(rx, 0.07f, rz).setNor(0, 1, 0).setCol(c);
                b.triangle(V1, V2, V3); b.triangle(V1, V3, V2);
            }
        }
        if (!boost) { // bubbles
            int i = t.wrapIdx(i0 + steps / 2);
            col(b, 0x8D6E63);
            sph(b, t.x[i] + t.rx(i) * (p.lat + 0.8f), 0.1f, t.z[i] + t.rz(i) * (p.lat + 0.8f), 0.4f, 0.2f, 0.4f, 6);
            sph(b, t.x[i] + t.rx(i) * (p.lat - 1.2f), 0.1f, t.z[i] + t.rz(i) * (p.lat - 1.2f), 0.3f, 0.15f, 0.3f, 6);
            b.setVertexTransform(M.idt());
        }
    }

    /** Strip whose height changes from y0 at sample i to y1 at i+1. */
    private static void stripY(MeshPartBuilder b, Track t, int i, float la, float lb, float y0, float y1, int rgb) {
        int j = t.wrapIdx(i + 1);
        float ax = t.x[i] + t.rx(i) * la, az = t.z[i] + t.rz(i) * la, bx = t.x[i] + t.rx(i) * lb, bz = t.z[i] + t.rz(i) * lb;
        float cx = t.x[j] + t.rx(j) * lb, cz = t.z[j] + t.rz(j) * lb, dx = t.x[j] + t.rx(j) * la, dz = t.z[j] + t.rz(j) * la;
        quad(b, ax, y0, az, bx, y0, bz, cx, y1, cz, dx, y1, dz, rgb);
    }
    private static void wallAt(MeshPartBuilder b, Track t, int i, float lat, float y0, float y1, int rgb) {
        int j = t.wrapIdx(i + 1);
        float ax = t.x[i] + t.rx(i) * lat, az = t.z[i] + t.rz(i) * lat, dx = t.x[j] + t.rx(j) * lat, dz = t.z[j] + t.rz(j) * lat;
        quad(b, ax, 0, az, ax, y0, az, dx, y1, dz, dx, 0, dz, rgb);
    }

    private void ramp(MeshPartBuilder b, Track t, Track.Pad p, Theme th) {
        int i0 = t.idxAt(p.s), n = Math.max(2, Math.round(p.len / t.step()));
        float la = p.lat - p.halfW, lb = p.lat + p.halfW;
        for (int k = 0; k < n; k++) {
            int i = t.wrapIdx(i0 + k);
            float y0 = Track.RAMP_H * k / n + 0.06f, y1 = Track.RAMP_H * (k + 1) / n + 0.06f;
            int c = k % 2 == 0 ? 0xFFB300 : 0xF57C00;
            stripY(b, t, i, la, lb, y0, y1, c);
            // painted arrow down the middle
            stripY(b, t, i, p.lat - 0.6f, p.lat + 0.6f, y0 + 0.02f, y1 + 0.02f, 0xFFFFFF);
            wallAt(b, t, i, la, y0, y1, 0x5D4037);
            wallAt(b, t, i, lb, y0, y1, 0x5D4037);
        }
        // the lip
        int e = t.wrapIdx(i0 + n);
        float ax = t.x[e] + t.rx(e) * la, az = t.z[e] + t.rz(e) * la, bx = t.x[e] + t.rx(e) * lb, bz = t.z[e] + t.rz(e) * lb;
        quad(b, ax, 0, az, bx, 0, bz, bx, Track.RAMP_H + 0.06f, bz, ax, Track.RAMP_H + 0.06f, az, 0x4E342E);
        b.setVertexTransform(M.idt());
    }

    private void obstacleStatic(MeshPartBuilder b, Track t, Track.Obstacle o) {
        int i = t.idxAt(o.s);
        float face = (float) Math.toDegrees(-Math.atan2(t.tz[i], t.tx[i]));
        switch (o.type) {
            case Track.OB_GEYSER:
                col(b, 0x3E2723); cyl(b, o.x, 0.05f, o.z, 3.2f, 0.25f, 3.2f, 12);
                col(b, 0xFF6D00); cyl(b, o.x, 0.1f, o.z, 1.8f, 0.25f, 1.8f, 10);
                col(b, 0xFFC107); cyl(b, o.x, 0.12f, o.z, 0.9f, 0.25f, 0.9f, 8);
                break;
            case Track.OB_LOG: {
                float L = t.wallLat + 0.5f;
                col(b, 0x5D4037);
                for (int sd = -1; sd <= 1; sd += 2) cyl(b, t.x[i] + t.rx(i) * L * sd, 5.5f, t.z[i] + t.rz(i) * L * sd, 1.0f, 11, 1.0f, 8);
                boxR(b, t.x[i], 11, t.z[i], 2 * L + 1, 0.9f, 0.9f, face - 90, 0, 0);
                col(b, 0x43A047); sph(b, t.x[i], 11.6f, t.z[i], 3, 0.8f, 1.2f, 8);
                break;
            }
            case Track.OB_STAMPEDE:
                for (int sd = -1; sd <= 1; sd += 2) {
                    int j = t.wrapIdx(i - 10);
                    float lat = (t.width + 3) * sd, sx = t.x[j] + t.rx(j) * lat, sz = t.z[j] + t.rz(j) * lat;
                    float fj = (float) Math.toDegrees(-Math.atan2(t.tz[j], t.tx[j]));
                    col(b, 0x6D4C41); cyl(b, sx, 1.6f, sz, 0.25f, 3.2f, 0.25f, 6);
                    col(b, 0xFFC107); boxR(b, sx, 3.6f, sz, 0.15f, 1.9f, 1.9f, fj, 0, 45);
                    col(b, 0x111111); boxR(b, sx - t.tx[j] * 0.1f, 3.75f, sz - t.tz[j] * 0.1f, 0.12f, 0.9f, 0.22f, fj, 0, 0);
                    boxR(b, sx - t.tx[j] * 0.1f, 3.05f, sz - t.tz[j] * 0.1f, 0.12f, 0.22f, 0.22f, fj, 0, 0);
                }
                // dusty track across the road
                b.setVertexTransform(M.idt());
                for (int k = -2; k < 2; k++) strip(b, t, t.wrapIdx(i + k), -t.wallLat, t.wallLat, 0.045f, k % 2 == 0 ? 0xA1887F : 0x8D6E63);
                break;
            case Track.OB_RIVER: {
                b.setVertexTransform(M.idt());
                int n = Math.round(o.len / t.step());
                for (int k = 0; k < n; k++) {
                    int ii = t.wrapIdx(i + k);
                    strip(b, t, ii, -t.wallLat - 4, t.wallLat + 4, 0.06f, k % 2 == 0 ? 0x29B6F6 : 0x4FC3F7);
                    for (int f = 0; f < 4; f++) { float fl = -t.wallLat + (f * 7 + k * 3) % (2 * t.wallLat); strip(b, t, ii, fl, fl + 1.6f, 0.07f, 0xE1F5FE); }
                }
                col(b, 0x8D6E63); // stones on the banks
                for (int k = 0; k < 6; k++) { int ii = t.wrapIdx(i + (k % 2 == 0 ? -1 : n)); float lat = -t.wallLat + k * t.wallLat / 2.5f; sph(b, t.x[ii] + t.rx(ii) * lat, 0.2f, t.z[ii] + t.rz(ii) * lat, 1.0f, 0.5f, 0.8f, 6); }
                break;
            }
            case Track.OB_WAVE: {
                b.setVertexTransform(M.idt());
                int n = Math.round(o.len / t.step());
                for (int k = 0; k < n; k++) {
                    int ii = t.wrapIdx(i + k);
                    float edge = t.width + 1.2f;
                    if (o.side > 0) strip(b, t, ii, edge, t.wallLat + 40, 0.03f, k % 2 == 0 ? 0x4DD0E1 : 0x80DEEA);
                    else strip(b, t, ii, -t.wallLat - 40, -edge, 0.03f, k % 2 == 0 ? 0x4DD0E1 : 0x80DEEA);
                    strip(b, t, ii, -t.width, t.width, 0.025f, k % 2 == 0 ? 0x8E9BA0 : 0x7E8B90); // wet road
                }
                break;
            }
        }
        b.setVertexTransform(M.idt());
    }

    static int shade(int rgb, float f) {
        int r = Math.min(255, (int) (((rgb >> 16) & 255) * f)), g = Math.min(255, (int) (((rgb >> 8) & 255) * f)), bl = Math.min(255, (int) ((rgb & 255) * f));
        return (r << 16) | (g << 8) | bl;
    }

    private void decor(MeshPartBuilder b, Track.Decor d, Theme th, int theme) {
        float x = d.x, z = d.z, s = d.scale;
        float ry = d.rot;
        switch (d.kind) {
            case Track.DECOR_PALM: {
                int segs = 6; float lean = (float) Math.sin(ry) * 0.25f, leanz = (float) Math.cos(ry) * 0.25f;
                for (int k = 0; k < segs; k++) {
                    col(b, k % 2 == 0 ? 0x8D6E4E : 0x7B5E40);
                    cyl(b, x + lean * k * s, (0.6f + k * 1.1f) * s, z + leanz * k * s, 0.75f * s - k * 0.05f * s, 1.15f * s, 0.75f * s - k * 0.05f * s, 7);
                }
                float tx = x + lean * segs * s, ty = (0.6f + segs * 1.1f) * s, tz = z + leanz * segs * s;
                for (int l = 0; l < 6; l++) {
                    float a = ry + l * 60;
                    col(b, l % 2 == 0 ? 0x2E9E44 : 0x47C25B);
                    b.setVertexTransform(M.setToTranslation(tx, ty, tz).rotate(Vector3.Y, a).translate(1.6f * s, -0.35f * s, 0).rotate(Vector3.Z, -22).scale(2.2f * s, 0.18f * s, 0.65f * s));
                    SphereShapeBuilder.build(b, 1, 1, 1, 8, 5);
                }
                col(b, 0x6B4423); sph(b, tx + 0.4f * s, ty - 0.4f * s, tz, 0.35f * s, 0.35f * s, 0.35f * s, 6); sph(b, tx - 0.2f * s, ty - 0.45f * s, tz + 0.35f * s, 0.35f * s, 0.35f * s, 0.35f * s, 6);
                break;
            }
            case Track.DECOR_BUSH: {
                int g1 = theme == Data.THEME_MARSH ? 0x55772F : 0x388E3C, g2 = theme == Data.THEME_MARSH ? 0x6B8E23 : 0x4CAF50;
                col(b, g1); sph(b, x, 1.0f * s, z, 1.8f * s, 1.4f * s, 1.8f * s, 8);
                col(b, g2); sph(b, x + 1.2f * s, 0.8f * s, z + 0.6f * s, 1.3f * s, 1.1f * s, 1.3f * s, 7); sph(b, x - 1.0f * s, 0.7f * s, z - 0.8f * s, 1.2f * s, 1.0f * s, 1.2f * s, 7);
                if (d.rot > 200) { col(b, 0xE53935); sph(b, x + 0.5f * s, 2.2f * s, z, 0.25f * s, 0.25f * s, 0.25f * s, 5); sph(b, x - 0.6f * s, 1.9f * s, z + 0.7f * s, 0.25f * s, 0.25f * s, 0.25f * s, 5); }
                break;
            }
            case Track.DECOR_ROCK: {
                int g = theme == Data.THEME_BEACH ? 0xBCAAA4 : theme == Data.THEME_BONES ? 0xB08A5A : 0x8D8D93;
                col(b, g); sphR(b, x, 0.6f * s, z, 2.2f * s, 1.4f * s, 1.7f * s, 6, ry, 8);
                col(b, shade(g, 0.85f)); sphR(b, x + 1.4f * s, 0.4f * s, z + 0.6f * s, 1.0f * s, 0.8f * s, 0.9f * s, 5, ry * 2, 0);
                break;
            }
            case Track.DECOR_FLOWER: {
                int[] petals = {0xFF4081, 0xFFEB3B, 0x7C4DFF, 0xFF7043, 0x40C4FF};
                int pc = petals[(int) (ry / 72) % petals.length];
                col(b, 0x388E3C); cyl(b, x, 0.9f * s, z, 0.15f * s, 1.8f * s, 0.15f * s, 5);
                col(b, 0x43A047); sphR(b, x + 0.4f * s, 0.6f * s, z, 0.6f * s, 0.1f * s, 0.3f * s, 6, ry, 10);
                col(b, pc); for (int p = 0; p < 5; p++) { float a = p * 1.256f; sph(b, x + (float) Math.cos(a) * 0.5f * s, 1.9f * s, z + (float) Math.sin(a) * 0.5f * s, 0.42f * s, 0.18f * s, 0.42f * s, 6); }
                col(b, 0xFFF59D); sph(b, x, 1.95f * s, z, 0.3f * s, 0.25f * s, 0.3f * s, 6);
                break;
            }
            case Track.DECOR_PILLAR: {
                col(b, 0xA1977F); box(b, x, 2.5f * s, z, 1.6f * s, 5 * s, 1.6f * s);
                col(b, 0x8A7F6E); box(b, x, 5.2f * s, z, 2.2f * s, 0.5f * s, 2.2f * s); box(b, x, 0.25f * s, z, 2.2f * s, 0.5f * s, 2.2f * s);
                col(b, 0x4CAF50); sph(b, x + 0.6f * s, 4.2f * s, z + 0.8f * s, 0.6f * s, 1.4f * s, 0.3f * s, 6);
                col(b, 0x2A2A2A); box(b, x + 0.81f * s, 3.4f * s, z - 0.3f * s, 0.02f, 0.3f * s, 0.3f * s); box(b, x + 0.81f * s, 3.4f * s, z + 0.3f * s, 0.02f, 0.3f * s, 0.3f * s);
                break;
            }
            case Track.DECOR_BONE: {
                col(b, 0xF4EEDC);
                b.setVertexTransform(M.setToTranslation(x, 0.4f * s, z).rotate(Vector3.Y, ry).rotate(Vector3.Z, 90).scale(0.45f * s, 4 * s, 0.45f * s));
                CylinderShapeBuilder.build(b, 1, 1, 1, 7);
                b.setVertexTransform(M.setToTranslation(x, 0.4f * s, z).rotate(Vector3.Y, ry).translate(2 * s, 0, 0).scale(0.7f * s, 0.7f * s, 1.1f * s));
                SphereShapeBuilder.build(b, 1, 1, 1, 7, 5);
                b.setVertexTransform(M.setToTranslation(x, 0.4f * s, z).rotate(Vector3.Y, ry).translate(-2 * s, 0, 0).scale(0.7f * s, 0.7f * s, 1.1f * s));
                SphereShapeBuilder.build(b, 1, 1, 1, 7, 5);
                break;
            }
            case Track.DECOR_REED: {
                for (int k = 0; k < 5; k++) {
                    float ox = (float) Math.cos(ry + k * 1.3f) * 0.7f * s, oz = (float) Math.sin(ry + k * 1.3f) * 0.7f * s;
                    col(b, 0x7C8B3A); cyl(b, x + ox, 1.4f * s, z + oz, 0.12f * s, 2.8f * s, 0.12f * s, 4);
                    col(b, 0x6D4C41); cyl(b, x + ox, 2.9f * s, z + oz, 0.25f * s, 0.7f * s, 0.25f * s, 6);
                }
                break;
            }
            case Track.DECOR_LAVAROCK: {
                col(b, 0x2B2020); sphR(b, x, 0.8f * s, z, 2.0f * s, 1.6f * s, 1.8f * s, 6, ry, 0);
                col(b, 0xFF5722); sphR(b, x + 0.5f * s, 1.5f * s, z, 0.9f * s, 0.5f * s, 0.9f * s, 6, ry, 0);
                col(b, 0xFFC107); sph(b, x + 0.6f * s, 1.75f * s, z, 0.4f * s, 0.25f * s, 0.4f * s, 5);
                break;
            }
            case Track.DECOR_MUSHROOM: {
                col(b, 0xFFF4E0); cyl(b, x, 1.0f * s, z, 0.7f * s, 2 * s, 0.7f * s, 8);
                int capc = ((int) ry) % 2 == 0 ? 0xE84A5F : 0x7E57C2;
                col(b, capc); sph(b, x, 2.2f * s, z, 1.8f * s, 1.0f * s, 1.8f * s, 10);
                col(b, 0xFFFFFF); sph(b, x + 0.8f * s, 2.7f * s, z, 0.35f * s, 0.25f * s, 0.35f * s, 5); sph(b, x - 0.5f * s, 2.8f * s, z + 0.6f * s, 0.3f * s, 0.25f * s, 0.3f * s, 5);
                break;
            }
            case Track.DECOR_BIG: big(b, x, z, s, ry, theme); break;
        }
        b.setVertexTransform(M.idt());
    }

    private void big(MeshPartBuilder b, float x, float z, float s, float ry, int theme) {
        switch (theme) {
            case Data.THEME_VOLCANO:
                col(b, 0x4E342E); cone(b, x, 0, z, 14 * s, 16 * s, 14 * s, 12, ry, 0, 0);
                col(b, 0xFF5722); cyl(b, x, 15.5f * s, z, 3.5f * s, 1f * s, 3.5f * s, 10);
                col(b, 0xFFC107); sph(b, x, 16.2f * s, z, 2.5f * s, 1f * s, 2.5f * s, 8);
                break;
            case Data.THEME_TEMPLE:
                for (int l = 0; l < 4; l++) { col(b, l % 2 == 0 ? 0xA1977F : 0x8A7F6E); box(b, x, (1.5f + l * 3) * s, z, (14 - l * 3) * s, 3 * s, (14 - l * 3) * s); }
                col(b, 0x5D4037); box(b, x, 14 * s, z, 3 * s, 3 * s, 3 * s);
                break;
            case Data.THEME_BONES: // giant skull
                col(b, 0xF4EEDC); sph(b, x, 5 * s, z, 7 * s, 6 * s, 6 * s, 12); sph(b, x + 5 * s, 2.5f * s, z, 4 * s, 2.5f * s, 4.5f * s, 10);
                col(b, 0x3E2723); sph(b, x + 5.5f * s, 6 * s, z - 2.2f * s, 1.6f * s, 1.6f * s, 1.6f * s, 8); sph(b, x + 5.5f * s, 6 * s, z + 2.2f * s, 1.6f * s, 1.6f * s, 1.6f * s, 8);
                break;
            case Data.THEME_WATERFALL:
                col(b, 0x6D6D72); box(b, x, 9 * s, z, 12 * s, 18 * s, 6 * s);
                col(b, 0x81D4FA); box(b, x + 3.1f * s, 8 * s, z, 0.4f, 16 * s, 3 * s);
                col(b, 0xE1F5FE); cyl(b, x + 4 * s, 0.2f, z, 5 * s, 0.4f, 5 * s, 12);
                col(b, 0x2E7D32); sph(b, x, 18.5f * s, z, 6 * s, 2 * s, 3.5f * s, 8);
                break;
            case Data.THEME_BEACH:
                col(b, 0xBCAAA4); box(b, x - 4 * s, 4 * s, z, 3 * s, 8 * s, 3 * s); box(b, x + 4 * s, 4 * s, z, 3 * s, 8 * s, 3 * s); box(b, x, 9 * s, z, 11 * s, 3 * s, 3 * s);
                break;
            case Data.THEME_MARSH:
                col(b, 0x5D4037); cyl(b, x, 5 * s, z, 3 * s, 10 * s, 3 * s, 9);
                col(b, 0x556B2F); sph(b, x, 11 * s, z, 8 * s, 4 * s, 8 * s, 10);
                col(b, 0x8BC34A); for (int v = 0; v < 6; v++) { float a = v * 1.05f; cyl(b, x + (float) Math.cos(a) * 6 * s, 7 * s, z + (float) Math.sin(a) * 6 * s, 0.2f, 6 * s, 0.2f, 4); }
                break;
            default: // giant jungle tree
                col(b, 0x6D4C41); cyl(b, x, 7 * s, z, 3 * s, 14 * s, 3 * s, 10);
                col(b, 0x5D4037); for (int r = 0; r < 4; r++) { float a = r * 1.57f + ry; cylR(b, x + (float) Math.cos(a) * 2 * s, 1 * s, z + (float) Math.sin(a) * 2 * s, 0.9f * s, 3 * s, 0.9f * s, 6, -a * 57.3f, 35, 0); }
                col(b, 0x2E7D32); sph(b, x, 15 * s, z, 9 * s, 5 * s, 9 * s, 12);
                col(b, 0x43A047); sph(b, x + 4 * s, 17 * s, z + 2 * s, 5 * s, 3.5f * s, 5 * s, 10); sph(b, x - 4 * s, 16.5f * s, z - 3 * s, 5 * s, 3.5f * s, 5 * s, 10);
        }
    }

    /** Distant scenery ring: mountains/hills and clouds, one model. */
    public Model buildBackdrop(Track t) {
        Theme th = theme(t.def.theme);
        float cx = 0, cz = 0; for (int i = 0; i < t.n; i++) { cx += t.x[i]; cz += t.z[i]; } cx /= t.n; cz /= t.n;
        final float fcx = cx, fcz = cz;
        return solid(b -> {
            col(b, th.ground); cyl(b, fcx, -0.3f, fcz, 900, 0.5f, 900, 32);
            java.util.Random r = new java.util.Random(t.def.name.hashCode() * 31L);
            int hill = t.def.theme == Data.THEME_VOLCANO ? 0x3E2723 : t.def.theme == Data.THEME_BEACH ? 0x26C6DA : t.def.theme == Data.THEME_BONES ? 0xB8895A : 0x2E7D32;
            for (int i = 0; i < 28; i++) {
                float a = i * (6.283f / 28) + r.nextFloat() * 0.1f, d = 260 + r.nextFloat() * 60;
                float h = 30 + r.nextFloat() * 50, w = 40 + r.nextFloat() * 40;
                if (t.def.theme == Data.THEME_BEACH) { col(b, i % 2 == 0 ? 0x26C6DA : 0x4DD0E1); cyl(b, fcx + (float) Math.cos(a) * d, 0, fcz + (float) Math.sin(a) * d, w * 1.5f, 0.6f, w * 1.5f, 10); continue; }
                col(b, i % 2 == 0 ? hill : shade(hill, 1.15f));
                sph(b, fcx + (float) Math.cos(a) * d, 0, fcz + (float) Math.sin(a) * d, w, h, w, 10);
            }
            for (int i = 0; i < 14; i++) {
                float a = r.nextFloat() * 6.283f, d = 150 + r.nextFloat() * 120, y = 60 + r.nextFloat() * 30;
                float px = fcx + (float) Math.cos(a) * d, pz = fcz + (float) Math.sin(a) * d;
                col(b, 0xFFFFFF);
                for (int k = 0; k < 4; k++) sph(b, px + k * 7 - 10, y + (k % 2) * 3, pz + (k % 3) * 3, 9, 5, 7, 8);
            }
        });
    }

    @Override public void dispose() { for (Model m : owned) m.dispose(); owned.clear(); }
}
