package dev.lumen.render;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Рисование в мире. Один экземпляр на кадр.
 * Все полигоны двусторонние: каждый четырёхугольник записывается в обоих порядках обхода,
 * поэтому эффект виден с любой стороны и под любым углом (иначе часть граней отсекается).
 * Буфер берётся заново для каждой фигуры, чтобы смена слоя не ломала запись вершин.
 */
public final class R3D {
    @FunctionalInterface
    public interface ColorFn {
        int at(float t);
    }

    public final VertexConsumerProvider consumers;
    public final Camera camera;
    public final Vec3d cam;
    public final float tickDelta;
    /** Базис плоскости экрана — для «спрайтов», всегда повёрнутых к камере. */
    public final Vec3d right;
    public final Vec3d up;
    public final Vec3d forward;

    private final MatrixStack matrices = new MatrixStack();
    private final MatrixStack.Entry entry;
    private final Matrix4f matrix;

    public R3D(WorldRenderContext ctx) {
        this.consumers = ctx.consumers();
        this.camera = ctx.camera();
        this.cam = camera.getPos();
        this.tickDelta = ctx.tickCounter().getTickDelta(true);
        this.entry = matrices.peek();
        this.matrix = entry.getPositionMatrix();

        double yaw = Math.toRadians(camera.getYaw());
        double pitch = Math.toRadians(camera.getPitch());
        this.forward = new Vec3d(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
        this.right = new Vec3d(-Math.cos(yaw), 0, -Math.sin(yaw)).normalize();
        this.up = right.crossProduct(forward).normalize();
    }

    public boolean valid() {
        return consumers != null && camera != null;
    }

    /** Стек матриц, совместимый с отрисовкой сущностей (координаты относительно камеры). */
    public MatrixStack matrices() {
        return matrices;
    }

    public VertexConsumer buffer(boolean glow) {
        return consumers.getBuffer(glow ? RenderLayer.getLightning() : RenderLayer.getDebugQuads());
    }

    private void v(VertexConsumer vc, double x, double y, double z, int color) {
        vc.vertex(matrix, (float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z)).color(color);
    }

    /** Двусторонний четырёхугольник. */
    public void quad(VertexConsumer vc,
                     double x1, double y1, double z1, int c1,
                     double x2, double y2, double z2, int c2,
                     double x3, double y3, double z3, int c3,
                     double x4, double y4, double z4, int c4) {
        v(vc, x1, y1, z1, c1);
        v(vc, x2, y2, z2, c2);
        v(vc, x3, y3, z3, c3);
        v(vc, x4, y4, z4, c4);
        v(vc, x4, y4, z4, c4);
        v(vc, x3, y3, z3, c3);
        v(vc, x2, y2, z2, c2);
        v(vc, x1, y1, z1, c1);
    }

    private void quad(VertexConsumer vc, Vec3d a, int ca, Vec3d b, int cb, Vec3d c, int cc, Vec3d d, int cd) {
        quad(vc, a.x, a.y, a.z, ca, b.x, b.y, b.z, cb, c.x, c.y, c.z, cc, d.x, d.y, d.z, cd);
    }

    /** Отправляет накопленную геометрию на отрисовку. */
    public void flush() {
        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(RenderLayer.getDebugQuads());
            immediate.draw(RenderLayer.getLightning());
            immediate.draw(RenderLayer.getLines());
        }
    }

    // ------------------------------------------------------------------ фигуры

    /** Плоское горизонтальное кольцо. */
    public void ring(double cx, double cy, double cz, double rIn, double rOut, int segments,
                     ColorFn inner, ColorFn outer, boolean glow) {
        VertexConsumer vc = buffer(glow);
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments, t1 = (i + 1) / (float) segments;
            double a0 = t0 * Math.PI * 2, a1 = t1 * Math.PI * 2;
            double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
            quad(vc, cx + c0 * rIn, cy, cz + s0 * rIn, inner.at(t0),
                    cx + c0 * rOut, cy, cz + s0 * rOut, outer.at(t0),
                    cx + c1 * rOut, cy, cz + s1 * rOut, outer.at(t1),
                    cx + c1 * rIn, cy, cz + s1 * rIn, inner.at(t1));
        }
    }

    /** Кольцо в произвольной плоскости (заданной двумя осями). */
    public void ringAxes(Vec3d center, Vec3d axisA, Vec3d axisB, double rIn, double rOut, int segments,
                         ColorFn inner, ColorFn outer, boolean glow) {
        VertexConsumer vc = buffer(glow);
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments, t1 = (i + 1) / (float) segments;
            double a0 = t0 * Math.PI * 2, a1 = t1 * Math.PI * 2;
            Vec3d d0 = axisA.multiply(Math.cos(a0)).add(axisB.multiply(Math.sin(a0)));
            Vec3d d1 = axisA.multiply(Math.cos(a1)).add(axisB.multiply(Math.sin(a1)));
            quad(vc, center.add(d0.multiply(rIn)), inner.at(t0), center.add(d0.multiply(rOut)), outer.at(t0),
                    center.add(d1.multiply(rOut)), outer.at(t1), center.add(d1.multiply(rIn)), inner.at(t1));
        }
    }

    /** Вертикальная «стенка» цилиндра от cy до cy + height. */
    public void band(double cx, double cy, double cz, double radius, double height, int segments,
                     ColorFn bottom, ColorFn top, boolean glow) {
        VertexConsumer vc = buffer(glow);
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments, t1 = (i + 1) / (float) segments;
            double a0 = t0 * Math.PI * 2, a1 = t1 * Math.PI * 2;
            double x0 = cx + Math.cos(a0) * radius, z0 = cz + Math.sin(a0) * radius;
            double x1 = cx + Math.cos(a1) * radius, z1 = cz + Math.sin(a1) * radius;
            quad(vc, x0, cy, z0, bottom.at(t0), x0, cy + height, z0, top.at(t0),
                    x1, cy + height, z1, top.at(t1), x1, cy, z1, bottom.at(t1));
        }
    }

    /** Конус: основание на baseY, вершина на apexY. */
    public void cone(double cx, double baseY, double cz, double radius, double apexY, int segments,
                     ColorFn base, int apexColor, boolean glow) {
        VertexConsumer vc = buffer(glow);
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments, t1 = (i + 1) / (float) segments;
            double a0 = t0 * Math.PI * 2, a1 = t1 * Math.PI * 2;
            quad(vc, cx + Math.cos(a0) * radius, baseY, cz + Math.sin(a0) * radius, base.at(t0),
                    cx + Math.cos(a1) * radius, baseY, cz + Math.sin(a1) * radius, base.at(t1),
                    cx, apexY, cz, apexColor, cx, apexY, cz, apexColor);
        }
    }

    /** Мягкий светящийся круг, повёрнутый к камере. */
    public void glowDot(double x, double y, double z, double radius, int center, int edge, int segments) {
        VertexConsumer vc = buffer(true);
        for (int i = 0; i < segments; i++) {
            double a0 = i / (double) segments * Math.PI * 2, a1 = (i + 1) / (double) segments * Math.PI * 2;
            Vec3d p0 = right.multiply(Math.cos(a0) * radius).add(up.multiply(Math.sin(a0) * radius));
            Vec3d p1 = right.multiply(Math.cos(a1) * radius).add(up.multiply(Math.sin(a1) * radius));
            quad(vc, x, y, z, center, x + p0.x, y + p0.y, z + p0.z, edge,
                    x + p1.x, y + p1.y, z + p1.z, edge, x, y, z, center);
        }
    }

    /** Кольцо в плоскости экрана (для эффектов удара). */
    public void screenRing(double x, double y, double z, double rIn, double rOut, double rotation, int segments,
                           ColorFn color, boolean glow) {
        VertexConsumer vc = buffer(glow);
        for (int i = 0; i < segments; i++) {
            float t0 = i / (float) segments, t1 = (i + 1) / (float) segments;
            double a0 = rotation + t0 * Math.PI * 2, a1 = rotation + t1 * Math.PI * 2;
            Vec3d d0 = right.multiply(Math.cos(a0)).add(up.multiply(Math.sin(a0)));
            Vec3d d1 = right.multiply(Math.cos(a1)).add(up.multiply(Math.sin(a1)));
            int c0 = color.at(t0), c1 = color.at(t1);
            quad(vc, x + d0.x * rIn, y + d0.y * rIn, z + d0.z * rIn, c0,
                    x + d0.x * rOut, y + d0.y * rOut, z + d0.z * rOut, c0,
                    x + d1.x * rOut, y + d1.y * rOut, z + d1.z * rOut, c1,
                    x + d1.x * rIn, y + d1.y * rIn, z + d1.z * rIn, c1);
        }
    }

    /** Ромб/квадрат-маркер в плоскости экрана. */
    public void screenDiamond(double x, double y, double z, double size, double rotation, int color, boolean glow) {
        VertexConsumer vc = buffer(glow);
        Vec3d[] p = new Vec3d[4];
        for (int i = 0; i < 4; i++) {
            double a = rotation + i * Math.PI / 2;
            p[i] = new Vec3d(x, y, z).add(right.multiply(Math.cos(a) * size)).add(up.multiply(Math.sin(a) * size));
        }
        quad(vc, p[0], color, p[1], color, p[2], color, p[3], color);
    }

    public void boxFilled(Box b, int color, boolean glow) {
        boxGradient(b, v -> color, glow);
    }

    public void line(double x1, double y1, double z1, double x2, double y2, double z2, int c1, int c2) {
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLines());
        lineInto(vc, x1, y1, z1, x2, y2, z2, c1, c2);
    }

    private void lineInto(VertexConsumer vc, double x1, double y1, double z1, double x2, double y2, double z2, int c1, int c2) {
        float dx = (float) (x2 - x1), dy = (float) (y2 - y1), dz = (float) (z2 - z1);
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-6f) return;
        dx /= len;
        dy /= len;
        dz /= len;
        vc.vertex(matrix, (float) (x1 - cam.x), (float) (y1 - cam.y), (float) (z1 - cam.z)).color(c1).normal(entry, dx, dy, dz);
        vc.vertex(matrix, (float) (x2 - cam.x), (float) (y2 - cam.y), (float) (z2 - cam.z)).color(c2).normal(entry, dx, dy, dz);
    }

    public void boxOutline(Box b, int color) {
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLines());
        double x1 = b.minX, y1 = b.minY, z1 = b.minZ, x2 = b.maxX, y2 = b.maxY, z2 = b.maxZ;
        lineInto(vc, x1, y1, z1, x2, y1, z1, color, color);
        lineInto(vc, x2, y1, z1, x2, y1, z2, color, color);
        lineInto(vc, x2, y1, z2, x1, y1, z2, color, color);
        lineInto(vc, x1, y1, z2, x1, y1, z1, color, color);
        lineInto(vc, x1, y2, z1, x2, y2, z1, color, color);
        lineInto(vc, x2, y2, z1, x2, y2, z2, color, color);
        lineInto(vc, x2, y2, z2, x1, y2, z2, color, color);
        lineInto(vc, x1, y2, z2, x1, y2, z1, color, color);
        lineInto(vc, x1, y1, z1, x1, y2, z1, color, color);
        lineInto(vc, x2, y1, z1, x2, y2, z1, color, color);
        lineInto(vc, x2, y1, z2, x2, y2, z2, color, color);
        lineInto(vc, x1, y1, z2, x1, y2, z2, color, color);
    }

    /** Веер от центра к точкам контура. Цвет края — по положению на контуре. */
    public void fan(Vec3d center, List<Vec3d> perimeter, int centerColor, ColorFn edge, boolean glow) {
        if (perimeter.size() < 2) return;
        VertexConsumer vc = buffer(glow);
        int n = perimeter.size();
        for (int i = 0; i < n - 1; i++) {
            Vec3d a = perimeter.get(i), b = perimeter.get(i + 1);
            quad(vc, center, centerColor, a, edge.at(i / (float) (n - 1)), b, edge.at((i + 1) / (float) (n - 1)), center, centerColor);
        }
    }

    /** Боксы только с «уголками» — короткими отрезками у каждой вершины. */
    public void boxCorners(Box b, double fraction, int color) {
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLines());
        double lx = (b.maxX - b.minX) * fraction, ly = (b.maxY - b.minY) * fraction, lz = (b.maxZ - b.minZ) * fraction;
        double[] xs = {b.minX, b.maxX}, ys = {b.minY, b.maxY}, zs = {b.minZ, b.maxZ};
        for (int ix = 0; ix < 2; ix++) for (int iy = 0; iy < 2; iy++) for (int iz = 0; iz < 2; iz++) {
            double x = xs[ix], y = ys[iy], z = zs[iz];
            double dx = ix == 0 ? lx : -lx, dy = iy == 0 ? ly : -ly, dz = iz == 0 ? lz : -lz;
            lineInto(vc, x, y, z, x + dx, y, z, color, color);
            lineInto(vc, x, y, z, x, y + dy, z, color, color);
            lineInto(vc, x, y, z, x, y, z + dz, color, color);
        }
    }

    /** Заливка бокса с цветом, зависящим от положения вершины (перелив по граням). */
    public void boxGradient(Box b, java.util.function.ToIntFunction<Vec3d> colorAt, boolean glow) {
        VertexConsumer vc = buffer(glow);
        double x1 = b.minX, y1 = b.minY, z1 = b.minZ, x2 = b.maxX, y2 = b.maxY, z2 = b.maxZ;
        double[][] faces = {
                {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2},
                {x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1},
                {x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1},
                {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2},
                {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1},
                {x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2}};
        for (double[] f : faces) {
            Vec3d a = new Vec3d(f[0], f[1], f[2]), b2 = new Vec3d(f[3], f[4], f[5]), c = new Vec3d(f[6], f[7], f[8]), d = new Vec3d(f[9], f[10], f[11]);
            quad(vc, a, colorAt.applyAsInt(a), b2, colorAt.applyAsInt(b2), c, colorAt.applyAsInt(c), d, colorAt.applyAsInt(d));
        }
    }

    /** Ломаная по точкам, цвет по положению на линии (0..1). */
    public void polyline(List<Vec3d> points, ColorFn color) {
        if (points.size() < 2) return;
        VertexConsumer vc = consumers.getBuffer(RenderLayer.getLines());
        int n = points.size() - 1;
        for (int i = 0; i < n; i++) {
            Vec3d a = points.get(i), b = points.get(i + 1);
            lineInto(vc, a.x, a.y, a.z, b.x, b.y, b.z, color.at(i / (float) n), color.at((i + 1) / (float) n));
        }
    }

    /** Лента по точкам: вертикальные полосы высотой height. Цвет по положению (0 — хвост, 1 — голова). */
    public void ribbon(List<Vec3d> points, double height, ColorFn bottom, ColorFn top, boolean glow) {
        if (points.size() < 2) return;
        VertexConsumer vc = buffer(glow);
        int n = points.size() - 1;
        for (int i = 0; i < n; i++) {
            Vec3d a = points.get(i), b = points.get(i + 1);
            float t0 = i / (float) n, t1 = (i + 1) / (float) n;
            quad(vc, a.x, a.y, a.z, bottom.at(t0), a.x, a.y + height, a.z, top.at(t0),
                    b.x, b.y + height, b.z, top.at(t1), b.x, b.y, b.z, bottom.at(t1));
        }
    }

    /** Лента, повёрнутая к камере (толстая светящаяся линия). */
    public void beam(List<Vec3d> points, double width, ColorFn color, boolean glow) {
        if (points.size() < 2) return;
        VertexConsumer vc = buffer(glow);
        int n = points.size() - 1;
        for (int i = 0; i < n; i++) {
            Vec3d a = points.get(i), b = points.get(i + 1);
            Vec3d dir = b.subtract(a);
            if (dir.lengthSquared() < 1e-8) continue;
            Vec3d toCam = cam.subtract(a);
            Vec3d side = dir.crossProduct(toCam);
            if (side.lengthSquared() < 1e-8) continue;
            side = side.normalize().multiply(width / 2);
            int c0 = color.at(i / (float) n), c1 = color.at((i + 1) / (float) n);
            quad(vc, a.add(side), c0, b.add(side), c1, b.subtract(side), c1, a.subtract(side), c0);
        }
    }

    /** Произвольный четырёхугольник по четырём точкам. */
    public void quad4(Vec3d a, Vec3d b, Vec3d c, Vec3d d, int ca, int cb, int cc, int cd, boolean glow) {
        quad(buffer(glow), a, ca, b, cb, c, cc, d, cd);
    }
}
