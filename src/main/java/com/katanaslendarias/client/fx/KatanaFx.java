package com.katanaslendarias.client.fx;

import static com.katanaslendarias.client.fx.Real.*;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** The bodies of the 1.6.0 katanas: cherry tree and petals, temple bell, phoenix, great clock. */
final class KatanaFx {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private KatanaFx() {
    }

    private static double smooth(double x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static float sat(double v) {
        return (float) Mth.clamp(v, 0, 1);
    }

    private static Vec3 side(Vec3 d) {
        Vec3 s = d.cross(UP);
        return s.lengthSqr() < 1.0E-5 ? new Vec3(1, 0, 0) : s.normalize();
    }

    /** a flat card: p = centre relative to the camera, x and y = half axes, the texture's top at +y */
    private static void card(BufferBuilder b, boolean pt, Vec3 p, Vec3 x, Vec3 y, double r, double g, double bl, double a) {
        vert(b, pt, p.x - x.x + y.x, p.y - x.y + y.y, p.z - x.z + y.z, 0, 0, r, g, bl, a);
        vert(b, pt, p.x - x.x - y.x, p.y - x.y - y.y, p.z - x.z - y.z, 0, 1, r, g, bl, a);
        vert(b, pt, p.x + x.x - y.x, p.y + x.y - y.y, p.z + x.z - y.z, 1, 1, r, g, bl, a);
        vert(b, pt, p.x + x.x + y.x, p.y + x.y + y.y, p.z + x.z + y.z, 1, 0, r, g, bl, a);
    }

    /** petal number f, tumbling; light comes through it */
    private static void petal(BufferBuilder b, boolean pt, Ctx c, Vec3 p, float[] f, double size, double spin, double alpha) {
        double a = f[0] + spin * (0.7 + f[2]), e = f[1] + spin * (0.5 + f[3] * 0.9);
        Vec3 x = new Vec3(Math.cos(a), Math.sin(e) * 0.6, Math.sin(a)).normalize(), n = new Vec3(-Math.sin(a) * Math.cos(e), Math.sin(e), Math.cos(a) * Math.cos(e));
        Vec3 y = n.cross(x).normalize();
        double l = (0.62 + 0.42 * Math.abs(n.dot(c.sun))) * (0.35 + 0.65 * c.day), w = 0.94 + 0.12 * f[3];
        card(b, pt, p, x.scale(size * 0.8), y.scale(size), l * w, l * (0.94 + 0.06 * f[2]), l, alpha);
    }

    private static float[][] seeds(RandomSource rnd, int n) {
        float[][] o = new float[n][];
        for (int i = 0; i < n; i++) {
            o[i] = new float[] {rnd.nextFloat() * Mth.TWO_PI, rnd.nextFloat() * Mth.TWO_PI, (float) Math.sqrt(rnd.nextFloat()), rnd.nextFloat(), rnd.nextFloat() * Mth.TWO_PI,
                rnd.nextInt(16), 0.7F + rnd.nextFloat() * 0.65F, (float) rnd.nextGaussian()};
        }
        return o;
    }

    // ================================================================== petals
    static final class Petals extends Obj {
        final Vec3 to;
        final double r, h;
        final float[][] f;

        Petals(Vec3 pos, Vec3 to, double r, double h, int life) {
            super(pos, life);
            this.to = to.lengthSqr() < 1.0E-6 ? null : to;
            this.r = r;
            this.h = h;
            this.f = seeds(rnd, this.to != null ? 240 : h < -1.5 ? 1500 : h < 0 ? (int) (40 + r * 34) : r > 8 ? 1300 : 190);
        }

        private Vec3 at(float[] q, float age) {
            if (this.to != null) {
                // a river: the front runs ahead, the rest follows in a twisted stream
                double u = Mth.clamp(age * 0.075 - q[3] * 0.9, 0, 1), a = q[0] + u * 7, w = this.r * (0.35 + 0.65 * q[2]) * (0.4 + Math.sin(Math.PI * u));
                Vec3 d = this.to.subtract(this.pos), s = side(d.normalize()), v = s.cross(d.normalize());
                return this.pos.add(d.scale(u)).add(s.scale(Math.cos(a) * w)).add(v.scale(Math.sin(a) * w));
            }
            if (this.h < 0) {
                // a burst: thrown out fast, then every petal flutters down on its own
                double t = age, d = this.r * (1 - Math.exp(-t * 0.13)) * (0.25 + 0.75 * q[2]), el = Math.asin(q[3] * 0.95) * 0.9;
                double fall = Math.max(0, t - 8) * (0.045 + 0.04 * q[2]), sway = Math.sin(t * 0.11 + q[1]) * Math.min(1.2, t * 0.02);
                double y = this.pos.y + Math.sin(el) * d + 0.6 - fall;
                double x = this.pos.x + Math.cos(q[0]) * Math.cos(el) * d + Math.cos(q[4]) * sway, z = this.pos.z + Math.sin(q[0]) * Math.cos(el) * d + Math.sin(q[4]) * sway;
                return new Vec3(x, Math.max(y, this.pos.y - 2.4 + q[3] * 0.1), z);
            }
            // a storm: faster near the middle, rising in the core and sinking outside
            double a = q[0] + age * (0.16 - 0.10 * q[2]), d = this.r * (0.12 + 0.88 * q[2]) * (1 + 0.13 * Math.sin(age * 0.05 + q[1])), k = (q[3] + age * (0.010 - 0.013 * q[2]) + 4) % 1.0;
            return this.pos.add(Math.cos(a) * d, 0.15 + k * this.h * (0.55 + 0.45 * q[2]) + 0.5 * Math.sin(age * 0.13 + q[4]), Math.sin(a) * d);
        }

        @Override
        void solid(Ctx c) {
            float age = t(c), e = sat(age / 8F) * sat((this.life - age) / 14F);
            double size = this.h < -1.5 || this.r > 8 ? 0.26 : 0.17;
            mesh(c, PETAL, true, 0, (b, pt) -> {
                for (float[] q : this.f) {
                    if (this.to != null && age * 0.075 - q[3] * 0.9 < 0) {
                        continue;
                    }
                    Vec3 p = at(q, age).subtract(c.cam);
                    if (p.lengthSqr() < 1.2) {
                        continue;
                    }
                    // petals right in front of the lens stay small
                    petal(b, pt, c, p, q, size * q[6] * e * Mth.clamp(p.length() / 7, 0.12, 1), age * 0.21 + q[4], 1);
                }
            });
        }
    }

    // ================================================================== cherry tree
    static final class Tree extends Obj {
        private record Limb(Vec3 a, Vec3 m, Vec3 b, double ra, double rb) {
        }

        final double h;
        final List<Limb> limbs = new ArrayList<>();
        final List<Vec3> crowns = new ArrayList<>();
        final float[][] puffs, blossoms;

        Tree(Vec3 pos, double h, int life) {
            super(pos, life);
            this.h = h;
            grow(new Vec3(0, -0.8, 0), new Vec3(0.1, 1, 0.05).normalize(), h * 0.30, h * 0.052, 0);
            // roots holding the ground
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + rnd.nextDouble() * 0.5;
                Vec3 o = new Vec3(Math.cos(a), 0, Math.sin(a));
                this.limbs.add(new Limb(new Vec3(0, h * 0.05, 0), o.scale(h * 0.085).add(0, 0.25, 0), o.scale(h * 0.19).add(0, -0.7, 0), h * 0.03, h * 0.008));
            }
            this.puffs = seeds(rnd, this.crowns.size() * 7);
            this.blossoms = seeds(rnd, 1900);
        }

        private void grow(Vec3 p, Vec3 d, double len, double rad, int depth) {
            Vec3 s = side(d), v = s.cross(d);
            double bend = (rnd.nextDouble() - 0.5) * 0.42 * len;
            Vec3 end = p.add(d.scale(len)), mid = p.add(end).scale(0.5).add(s.scale(bend)).add(v.scale((rnd.nextDouble() - 0.5) * 0.3 * len));
            double out = rad * (depth == 0 ? 0.66 : 0.58);
            this.limbs.add(new Limb(p, mid, end, rad, out));
            if (depth >= 2) {
                this.crowns.add(end);
            }
            if (depth >= 4) {
                return;
            }
            int n = depth == 0 ? 4 : depth == 1 ? 3 : 2;
            double turn = rnd.nextDouble() * Math.PI * 2;
            for (int i = 0; i < n; i++) {
                double a = turn + i * Math.PI * 2 / n + (rnd.nextDouble() - 0.5) * 0.7, open = 0.62 + rnd.nextDouble() * 0.45;
                Vec3 nd = d.scale(Math.cos(open)).add(s.scale(Math.cos(a) * Math.sin(open))).add(v.scale(Math.sin(a) * Math.sin(open)));
                // the limbs of an old cherry reach sideways and then bow down a little
                nd = new Vec3(nd.x * 1.2, nd.y * (depth < 2 ? 0.8 : 0.55) + (depth < 2 ? 0.12 : 0.0), nd.z * 1.2).normalize();
                grow(end, nd, len * (0.66 + rnd.nextDouble() * 0.16), out * (depth == 0 ? 0.72 : 0.8), depth + 1);
            }
        }

        private double size(float age) {
            double g = smooth(age / 36F);
            return (g + 0.05 * Math.sin(g * Math.PI * 2) * (1 - g)) * smooth((this.life - age) / 13F);
        }

        @Override
        void solid(Ctx c) {
            float age = t(c);
            double g = size(age), lum = 0.35 + 0.65 * c.day;
            if (g < 0.02) {
                return;
            }
            Vec3 o = this.pos.subtract(c.cam);
            mesh(c, BARK, true, 0, (b, pt) -> {
                for (Limb l : this.limbs) {
                    int rows = 4, seg = l.ra > 0.3 ? 12 : 6;
                    Vec3[][] p = new Vec3[rows + 1][seg + 1], n = new Vec3[rows + 1][seg + 1];
                    for (int i = 0; i <= rows; i++) {
                        double u = i / (double) rows, v = 1 - u;
                        Vec3 at = l.a.scale(v * v).add(l.m.scale(2 * v * u)).add(l.b.scale(u * u)), d = l.m.subtract(l.a).scale(v).add(l.b.subtract(l.m).scale(u)).normalize(), s = side(d), w = s.cross(d);
                        double r = Mth.lerp(u, l.ra, l.rb) * (1 + 0.06 * Math.sin(i * 2.3 + l.ra * 40));
                        for (int j = 0; j <= seg; j++) {
                            double q = j % seg * Math.PI * 2 / seg;
                            n[i][j] = s.scale(Math.cos(q)).add(w.scale(Math.sin(q)));
                            p[i][j] = o.add(at.add(n[i][j].scale(r)).scale(g));
                        }
                    }
                    for (int i = 0; i < rows; i++) {
                        for (int j = 0; j < seg; j++) {
                            for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                                Vec3 x = p[i + q[0]][j + q[1]];
                                double k = (0.45 + 0.75 * Math.max(0, n[i + q[0]][j + q[1]].dot(c.sun))) * lum;
                                vert(b, pt, x.x, x.y, x.z, (j + q[1]) / (double) seg, (i + q[0]) / (double) rows * 2, k * 1.15, k * 1.05, k * 1.05, 1);
                            }
                        }
                    }
                }
            });
            double bloom = smooth((age - 12) / 26F) * smooth((this.life - 14 - age) / 14F);
            if (bloom < 0.02) {
                return;
            }
            // single blossoms give the clouds of the crown an edge
            mesh(c, PETAL, true, 0, (b, pt) -> {
                for (int i = 0; i < this.blossoms.length; i++) {
                    float[] f = this.blossoms[i];
                    Vec3 m = this.crowns.get(i % this.crowns.size());
                    double y = Mth.clamp(f[7] * 0.55, -1, 1), q = Math.sqrt(1 - y * y), r = this.h * 0.088 * (0.7 + 0.45 * f[2]);
                    petal(b, pt, c, o.add(m.add(Math.cos(f[0]) * q * r, y * r * 0.7, Math.sin(f[0]) * q * r).scale(g)), f, 0.30 * f[6] * bloom, 0.12 * Math.sin(age * 0.09 + f[1]), 1);
                }
            });
        }

        @Override
        void volume(Ctx c) {
            float age = t(c);
            double g = size(age), bloom = smooth((age - 8) / 26F) * smooth((this.life - 14 - age) / 14F);
            if (bloom < 0.02) {
                return;
            }
            for (int i = 0; i < this.puffs.length; i++) {
                float[] f = this.puffs[i];
                Vec3 m = this.crowns.get(i % this.crowns.size());
                double y = Mth.clamp(f[7] * 0.5, -1, 1), q = Math.sqrt(1 - y * y), r = this.h * 0.066 * f[2];
                float l = (0.98F + 0.22F * (float) y + 0.1F * (f[3] - 0.5F)) * (0.35F + 0.65F * c.day);
                c.puff(this.pos.x + (m.x + Math.cos(f[0]) * q * r) * g, this.pos.y + (m.y + y * r * 0.75) * g, this.pos.z + (m.z + Math.sin(f[0]) * q * r) * g, this.h * 0.074 * f[6] * bloom,
                    f[4] + 0.05F * Mth.sin(age * 0.05F + f[1]), (int) f[5], false, l * 1.10F, l * (0.80F + 0.10F * f[3]), l * (0.90F + 0.06F * f[3]), 0.84F * (float) bloom);
            }
        }
    }

    // ================================================================== temple bell
    static final class Bell extends Obj {
        /** ticks of the strokes and of the fall, the same clock as KLFour */
        private static final int FIRST = 10, STEP = 12, STROKES = 9, LAND = 122;
        private static final double[][] PROFILE = {{0.90, 0.00}, {1.00, 0.02}, {1.01, 0.16}, {0.955, 0.24}, {0.93, 0.60}, {0.91, 1.10}, {0.885, 1.60}, {0.83, 2.00}, {0.72, 2.28}, {0.52, 2.48}, {0.26, 2.58}, {0.0, 2.60}};
        final Vec3 ground, beam;
        final double r;
        final float[][] dust;

        Bell(Vec3 pos, Vec3 ground, double r, int life) {
            super(pos, life);
            this.ground = ground;
            this.r = r;
            double a = rnd.nextDouble() * Math.PI * 2;
            this.beam = new Vec3(Math.cos(a), 0, Math.sin(a));
            this.dust = seeds(rnd, 90);
        }

        /** ticks since the last stroke, or -1 */
        private static double since(float age) {
            return age < FIRST ? -1 : age - FIRST - Math.min(STROKES - 1, Math.floor((age - FIRST) / STEP)) * STEP;
        }

        @Override
        void solid(Ctx c) {
            float age = t(c);
            double come = smooth(age / 10F), k = Mth.clamp((age - (LAND - 16)) / 16.0, 0, 1), s = since(age);
            Vec3 rim = this.pos.add(0, 16 * (1 - come), 0);
            rim = rim.add(0, (this.ground.y - 0.6 - rim.y) * k * k, 0);
            double swing = s < 0 || k > 0 ? 0 : 0.11 * Math.exp(-s * 0.05) * Math.sin(s * 0.42), hum = s < 0 ? 0 : 0.006 * Math.exp(-s * 0.2) * Math.sin(s * 5);
            if (k >= 1) {
                swing = 0.16 * (1 - Math.exp(-(age - LAND) * 0.12)) + 0.05 * Math.exp(-(age - LAND) * 0.1) * Math.sin((age - LAND) * 0.6);
            }
            float out = sat((this.life - age) / 12F) * sat(age / 5F);
            double cs = Math.cos(swing), sn = Math.sin(swing), top = 2.6 * this.r;
            Vec3 o = rim.subtract(c.cam), d = this.beam, e = new Vec3(-d.z, 0, d.x);
            double lum = 0.4 + 0.6 * c.day, wide = this.r * (1 + hum);
            Vec3 eye = o.add(0, this.r, 0).scale(-1).normalize(), half = eye.add(c.sun).normalize();
            for (int pass = 0; pass < 2; pass++) {
                final boolean inner = pass == 1;
                int seg = 72, rows = PROFILE.length - 1;
                Vec3[][] p = new Vec3[rows + 1][seg + 1], n = new Vec3[rows + 1][seg + 1];
                for (int i = 0; i <= rows; i++) {
                    double[] q = PROFILE[i], q0 = PROFILE[Math.max(0, i - 1)], q1 = PROFILE[Math.min(rows, i + 1)];
                    double nr = q1[1] - q0[1], ny = q0[0] - q1[0], nl = Math.sqrt(nr * nr + ny * ny);
                    for (int j = 0; j <= seg; j++) {
                        double a = j % seg * Math.PI * 2 / seg, rr = q[0] * wide * (inner ? 0.93 : 1), x = Math.cos(a) * rr, z = Math.sin(a) * rr, y = q[1] * this.r * (inner ? 0.97 : 1) - top;
                        p[i][j] = o.add(0, top, 0).add(d.scale(x * cs + y * sn)).add(e.scale(z)).add(0, y * cs - x * sn, 0);
                        double nx = Math.cos(a) * nr / nl, nz = Math.sin(a) * nr / nl, nn = ny / nl;
                        n[i][j] = d.scale(nx * cs + nn * sn).add(e.scale(nz)).add(0, nn * cs - nx * sn, 0);
                    }
                }
                mesh(c, BRONZE, out > 0.98F, 0, (b, pt) -> {
                    for (int i = 0; i < rows; i++) {
                        for (int j = 0; j < seg; j++) {
                            for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                                Vec3 x = p[i + q[0]][j + q[1]], m = n[i + q[0]][j + q[1]];
                                double l = inner ? 0.16 : (0.42 + 0.72 * Math.max(0, m.dot(c.sun)) + 0.10 * Math.max(0, m.y)) * lum, sp = inner ? 0 : Math.pow(Math.max(0, m.dot(half)), 22) * 0.55 * lum;
                                vert(b, pt, x.x, x.y, x.z, (j + q[1]) / (double) seg, 1 - PROFILE[i + q[0]][1] / 2.6 * 0.94, l * 1.25 + sp, l * 1.2 + sp * 0.9, l * 1.1 + sp * 0.6, out);
                            }
                        }
                    }
                });
            }
            // the dragon loop on the crown
            Vec3 crown = o.add(0, top, 0);
            tube(c, BRONZE, u -> crown.add(d.scale(Math.cos(Math.PI * u) * this.r * 0.30)).add(0, Math.sin(Math.PI * u) * this.r * 0.42 - 0.05 * this.r, 0), this.r * 0.085, this.r * 0.085, 14, 10, lum * 1.1, out);
            // the hanging log that strikes it
            if (k <= 0 && out > 0.9F) {
                double u = s < 0 ? Mth.clamp(age / FIRST, 0, 1) : Mth.clamp(s / STEP, 0, 1), back = s < 0 ? 1.7 * (1 - u * u) : s > STEP ? 1.7 : 1.7 * Math.pow(Math.sin(Math.PI * Math.pow(u, 0.75)), 0.9);
                Vec3 hit = o.add(d.scale(-this.r * (0.96 + back))).add(0, this.r * 0.62 + 0.16 * this.r * back * back * 0.4, 0);
                tube(c, BARK, v -> hit.add(d.scale(-v * this.r * 2.3)), this.r * 0.19, this.r * 0.19, 4, 14, lum * 1.5, 1);
                for (double v : new double[] {0.3, 1.9}) {
                    tube(c, BARK, w -> hit.add(d.scale(-v * this.r)).add(0, w * this.r * 2.6, 0), this.r * 0.025, this.r * 0.025, 2, 5, lum * 1.8, 1);
                }
            }
        }

        @Override
        void volume(Ctx c) {
            float age = t(c) - LAND;
            if (age < 0 || age > 40) {
                return;
            }
            double q = 1 - Math.exp(-age * 0.12);
            float[] col = Real.style(26).dust();
            for (float[] f : this.dust) {
                double d = this.r * (0.9 + 1.9 * q * (0.4 + f[3]));
                c.puff(this.ground.x + Math.cos(f[0]) * d, this.ground.y + 0.8 + f[2] * q * 2.6, this.ground.z + Math.sin(f[0]) * d, this.r * (0.28 + 0.3 * q) * f[6], f[4] + age * 0.02F, (int) f[5], false,
                    col[0] * c.day, col[1] * c.day, col[2] * c.day, 0.55F * (1 - age / 40F));
            }
        }
    }

    /** a round bar along a curve (camera space), lit by the sun */
    private static void tube(Ctx c, net.minecraft.resources.ResourceLocation tex, java.util.function.DoubleFunction<Vec3> line, double r0, double r1, int rows, int seg, double lum, float alpha) {
        Vec3[][] p = new Vec3[rows + 1][seg + 1], n = new Vec3[rows + 1][seg + 1];
        Vec3 first = line.apply(1).subtract(line.apply(0));
        Vec3 ref = Math.abs(first.normalize().y) > 0.9 ? new Vec3(1, 0, 0) : UP;
        for (int i = 0; i <= rows; i++) {
            double u = i / (double) rows;
            Vec3 at = line.apply(u), d = line.apply(Math.min(1, u + 0.02)).subtract(line.apply(Math.max(0, u - 0.02))).normalize(), s = d.cross(ref);
            s = s.lengthSqr() < 1.0E-5 ? side(d) : s.normalize();
            Vec3 w = s.cross(d);
            for (int j = 0; j <= seg; j++) {
                double q = j % seg * Math.PI * 2 / seg;
                n[i][j] = s.scale(Math.cos(q)).add(w.scale(Math.sin(q)));
                p[i][j] = at.add(n[i][j].scale(Mth.lerp(u, r0, r1)));
            }
        }
        mesh(c, tex, alpha > 0.98F, 0, (b, pt) -> {
            for (int i = 0; i < rows; i++) {
                for (int j = 0; j < seg; j++) {
                    for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                        Vec3 x = p[i + q[0]][j + q[1]];
                        double l = (0.45 + 0.75 * Math.max(0, n[i + q[0]][j + q[1]].dot(c.sun))) * lum;
                        vert(b, pt, x.x, x.y, x.z, (j + q[1]) / (double) seg, (i + q[0]) / (double) rows, l, l, l, alpha);
                    }
                }
            }
            // flat ends
            for (int i = 0; i <= rows; i += rows) {
                Vec3 m = p[i][0].add(p[i][seg / 2]).scale(0.5);
                for (int j = 0; j < seg; j++) {
                    for (Vec3 x : new Vec3[] {m, p[i][j], p[i][j + 1], m}) {
                        vert(b, pt, x.x, x.y, x.z, 0.5, 0.5, lum * 0.8, lum * 0.8, lum * 0.8, alpha);
                    }
                }
            }
        });
    }

    // ================================================================== phoenix
    static Vec3 phoenix(float partial) {
        for (int i = OBJS.size() - 1; i >= 0; i--) {
            if (OBJS.get(i) instanceof Phoenix p && p.mode == 0) {
                return p.centre(p.age + partial);
            }
        }
        return null;
    }

    static final class Phoenix extends Obj {
        final Vec3 to;
        final double s;
        final int mode;
        final double start;
        final float[][] f;

        Phoenix(Vec3 pos, Vec3 to, double s, int mode, int life) {
            super(pos, life);
            this.to = to;
            this.s = s;
            this.mode = mode;
            Vec3 d = pos.subtract(to);
            this.start = Math.atan2(d.z, d.x);
            this.f = seeds(rnd, mode == 2 ? 30 : mode == 1 ? 190 : 620);
        }

        private Vec3 orbit(double age) {
            double in = smooth((age - 96) / 26.0), r = Mth.lerp(in, 18, 3.5), h = Mth.lerp(in, 15 + 1.5 * Math.sin(age * 0.06), 37), a = this.start + age * 0.082;
            return this.to.add(Math.cos(a) * r, h, Math.sin(a) * r);
        }

        Vec3 centre(double age) {
            if (this.mode != 0) {
                double k = Mth.clamp(age / this.life, 0, 1.05);
                return this.pos.add(this.to.subtract(this.pos).scale(this.mode == 1 ? 0.35 * k + 0.65 * k * k * (3 - 2 * k) : k));
            }
            if (age < 24) {
                return this.pos.lerp(orbit(age), smooth(age / 24));
            }
            if (age > 124) {
                double k = Mth.clamp((age - 124) / (this.life - 125.0), 0, 1);
                return orbit(124).lerp(this.to.add(0, 1.5, 0), k * k * (0.6 + 0.4 * k));
            }
            return orbit(age);
        }

        private static void feather(BufferBuilder b, boolean pt, Vec3 root, Vec3 d, Vec3 w, double len, double width, double bend, Vec3 up, float[] tint, double a) {
            Vec3[] m = {root, root.add(d.scale(len * 0.5)).add(up.scale(bend * 0.3)), root.add(d.scale(len)).add(up.scale(bend))};
            for (int i = 0; i < 2; i++) {
                double v0 = 1 - i * 0.5, v1 = v0 - 0.5;
                Vec3 x = w.scale(width), p = m[i], q = m[i + 1];
                vert(b, pt, p.x - x.x, p.y - x.y, p.z - x.z, 0, v0, tint[0], tint[1], tint[2], a);
                vert(b, pt, p.x + x.x, p.y + x.y, p.z + x.z, 1, v0, tint[0], tint[1], tint[2], a);
                vert(b, pt, q.x + x.x, q.y + x.y, q.z + x.z, 1, v1, tint[0], tint[1], tint[2], a);
                vert(b, pt, q.x - x.x, q.y - x.y, q.z - x.z, 0, v1, tint[0], tint[1], tint[2], a);
            }
        }

        @Override
        void solid(Ctx c) {
            float age = t(c);
            float a = sat(age / (this.mode == 0 ? 12F : 2F)) * (this.mode == 1 ? sat((this.life - age) / 5F) : 1);
            Vec3 p = centre(age).subtract(c.cam), fw = centre(age + 0.6).subtract(centre(age - 0.6));
            if (fw.lengthSqr() < 1.0E-6) {
                fw = this.to.subtract(this.pos);
            }
            final Vec3 fwd = fw.normalize();
            if (this.mode == 2) {
                Vec3 w = side(fwd), u = w.cross(fwd);
                Vec3 ww = w.scale(Math.cos(age * 0.7)).add(u.scale(Math.sin(age * 0.7)));
                for (int pass = 0; pass < 2; pass++) {
                    final double al = pass == 0 ? 1 : 0.7;
                    mesh(c, FEATHER, false, pass, (b, pt) -> feather(b, pt, p.subtract(fwd.scale(this.s * 0.8)), fwd, ww, this.s * 1.8, this.s * 0.26, 0, u, rgb(1, 0.95, 0.85), al));
                }
                return;
            }
            double s = this.s, beat = age * 0.42, dive = this.mode == 0 ? smooth((age - 122) / 8.0) : 0;
            // leaning into the turn
            Vec3 r0 = side(fwd), u0 = r0.cross(fwd);
            double bank = this.mode == 0 && age > 20 ? 0.42 * (1 - dive) : 0;
            final Vec3 rt = r0.scale(Math.cos(bank)).subtract(u0.scale(Math.sin(bank))), up = u0.scale(Math.cos(bank)).add(r0.scale(Math.sin(bank)));
            double flap = Math.sin(beat) * 0.52 * (1 - dive) - 0.1 + dive * 0.35, lag = -Math.cos(beat) * 0.30 * (1 - dive);
            Vec3 head = p.add(fwd.scale(1.32 * s)).add(up.scale(0.26 * s)), chest = p.add(fwd.scale(0.45 * s)), tail = p.subtract(fwd.scale(0.85 * s));
            // body, neck and head: burning flesh under the feathers
            body(c, p, fwd, rt, up, s, a);
            ball(c, PLASMA, head, 0.17 * s, 14, 20, age * 0.02F, null, 1, rgb(1, 0.74, 0.28), a, 0, false);
            ball(c, PLASMA, head, 0.172 * s, 14, 20, -age * 0.03F, null, 1, rgb(1, 0.8, 0.4), a, 1, true);
            Vec3 mouth = head.add(fwd.scale(0.13 * s));
            mesh(c, BRASS, false, 0, (b, pt) -> {
                Vec3 tip = mouth.add(fwd.scale(0.30 * s)).subtract(up.scale(0.09 * s));
                Vec3[] q = {mouth.add(up.scale(0.085 * s)), mouth.add(rt.scale(0.07 * s)), mouth.subtract(up.scale(0.07 * s)), mouth.subtract(rt.scale(0.07 * s))};
                for (int i = 0; i < 4; i++) {
                    double l = 1.25 - i * 0.14;
                    for (Vec3 x : new Vec3[] {q[i], q[(i + 1) % 4], tip, tip}) {
                        vert(b, pt, x.x, x.y, x.z, 0.5, 0.5, l, l * 0.95, l * 0.7, a);
                    }
                }
            });
            for (int q = -1; q <= 1; q += 2) {
                ball(c, PLASMA, head.add(rt.scale(0.145 * s * q)).add(up.scale(0.05 * s)).add(fwd.scale(0.07 * s)), 0.035 * s, 6, 8, 0, null, 1, rgb(2, 2, 1.8), a, 0, false);
            }
            for (int pass = 0; pass < 2; pass++) {
                final double al = a * (pass == 0 ? 0.96 : 0.5);
                mesh(c, FEATHER, false, pass, (b, pt) -> {
                    // crest
                    for (int i = -2; i <= 2; i++) {
                        Vec3 d = fwd.scale(-0.8).add(up.scale(0.75 - Math.abs(i) * 0.12)).add(rt.scale(i * 0.20)).normalize();
                        feather(b, pt, head.add(up.scale(0.10 * s)), d, rt, (0.62 - Math.abs(i) * 0.08) * s, 0.06 * s, Math.sin(beat * 0.6 + i) * 0.06 * s, up, rgb(1, 0.95, 0.8), al);
                    }
                    // long tail, a wave runs down every plume
                    for (int i = -3; i <= 3; i++) {
                        Vec3 at = tail;
                        double len = (3.5 - Math.abs(i) * 0.42) * s, w = (0.20 - Math.abs(i) * 0.012) * s;
                        int n = 7;
                        for (int k = 0; k < n; k++) {
                            double ph = beat * 0.45 - k * 0.62 + i * 0.5;
                            Vec3 d = fwd.scale(-1).add(rt.scale(i * 0.13 * (1 - k * 0.07) + 0.10 * Math.cos(ph))).add(up.scale(-0.05 + 0.16 * Math.sin(ph) * (0.3 + k * 0.14))).normalize();
                            Vec3 nx = at.add(d.scale(len / n));
                            double v0 = 1 - k / (double) n, v1 = v0 - 1.0 / n;
                            Vec3 x = rt.scale(w);
                            vert(b, pt, at.x - x.x, at.y - x.y, at.z - x.z, 0, v0, 1, 0.92, 0.75, al);
                            vert(b, pt, at.x + x.x, at.y + x.y, at.z + x.z, 1, v0, 1, 0.92, 0.75, al);
                            vert(b, pt, nx.x + x.x, nx.y + x.y, nx.z + x.z, 1, v1, 1, 0.92, 0.75, al);
                            vert(b, pt, nx.x - x.x, nx.y - x.y, nx.z - x.z, 0, v1, 1, 0.92, 0.75, al);
                            at = nx;
                        }
                    }
                    for (int q = -1; q <= 1; q += 2) {
                        double a0 = 0.22 + flap, a1 = a0 - 0.22 + flap * 0.75, fold = 1 - 0.45 * dive;
                        Vec3 d0 = rt.scale(q * Math.cos(a0)).add(up.scale(Math.sin(a0))), d1 = rt.scale(q * Math.cos(a1)).add(up.scale(Math.sin(a1)));
                        Vec3 sh = chest.add(rt.scale(q * 0.20 * s)).add(up.scale(0.12 * s)), wr = sh.add(d0.scale(1.30 * s * fold)).add(fwd.scale((0.42 - 0.7 * dive) * s)), tp = wr.add(d1.scale(1.45 * s * fold)).subtract(fwd.scale((0.25 + 0.9 * dive) * s));
                        Vec3 n0 = d0.cross(fwd).normalize().scale(q), n1 = d1.cross(fwd).normalize().scale(q);
                        for (int i = 0; i < 10; i++) {
                            double k = i / 9.0;
                            Vec3 d = fwd.scale(-1 + 0.75 * k * (1 - dive)).add(d1.scale(0.12 + 1.0 * k * (1 - dive))).normalize();
                            feather(b, pt, wr.lerp(tp, k), d, n1.cross(d).normalize(), (1.45 + 0.35 * k) * s, 0.17 * s, lag * s * (0.5 + k * 0.5), n1, rgb(1, 0.86 + 0.1 * k, 0.72), al);
                        }
                        for (int i = 0; i < 9; i++) {
                            double k = i / 8.0;
                            Vec3 d = fwd.scale(-1).add(d0.scale(0.12 * k)).normalize();
                            feather(b, pt, sh.lerp(wr, k), d, n0.cross(d).normalize(), (1.0 + 0.40 * k) * s, 0.17 * s, lag * s * 0.35, n0, rgb(1, 0.82, 0.66), al);
                        }
                        for (int i = 0; i < 16; i++) {
                            double k = i / 15.0;
                            Vec3 nn = k < 0.5 ? n0 : n1, at = (k < 0.5 ? sh.lerp(wr, k * 2) : wr.lerp(tp, k * 2 - 1)).add(nn.scale(0.04 * s)).add(fwd.scale(0.10 * s));
                            Vec3 d = fwd.scale(-1).add((k < 0.5 ? d0 : d1).scale(0.35)).normalize();
                            feather(b, pt, at, d, nn.cross(d).normalize(), 0.66 * s, 0.12 * s, lag * s * 0.1, nn, rgb(1, 1, 0.92), al);
                        }
                    }
                });
            }
        }

        private static void body(Ctx c, Vec3 p, Vec3 f, Vec3 r, Vec3 u, double s, float a) {
            double[][] prof = {{-0.95, 0.02, 0.02}, {-0.75, 0.13, 0.0}, {-0.35, 0.27, 0.0}, {0.05, 0.34, 0.0}, {0.40, 0.32, 0.02}, {0.70, 0.22, 0.07}, {0.95, 0.14, 0.15}, {1.18, 0.12, 0.23}, {1.32, 0.10, 0.27}};
            int seg = 16, rows = prof.length - 1;
            // a glowing core under a moving skin of fire
            mesh(c, PUFFS, a > 0.98F, 0, (b, pt) -> skin(b, pt, prof, rows, seg, p, f, r, u, s, rgb(0.95, 0.42, 0.06), a, true));
            mesh(c, PLASMA, false, 1, (b, pt) -> skin(b, pt, prof, rows, seg, p, f, r, u, s * 1.01, rgb(1, 0.7, 0.3), a, false));
        }

        private static void skin(BufferBuilder b, boolean pt, double[][] prof, int rows, int seg, Vec3 p, Vec3 f, Vec3 r, Vec3 u, double s, float[] tint, float a, boolean plain) {
                for (int i = 0; i < rows; i++) {
                    for (int j = 0; j < seg; j++) {
                        for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                            double[] w = prof[i + q[0]];
                            double an = (j + q[1]) * Math.PI * 2 / seg, l = 0.95 + 0.25 * Math.sin(an);
                            Vec3 x = p.add(f.scale(w[0] * s)).add(u.scale((w[2] + Math.sin(an) * w[1]) * s)).add(r.scale(Math.cos(an) * w[1] * s));
                            vert(b, pt, x.x, x.y, x.z, plain ? 0.5625 : (j + q[1]) / (double) seg * 2, plain ? 0.125 : (i + q[0]) * 0.22, tint[0] * l * 1.2, tint[1] * l * 1.2, tint[2] * l * 1.2, a);
                        }
                    }
                }
        }

        @Override
        void volume(Ctx c) {
            float age = t(c);
            double span = this.mode == 2 ? 7 : this.mode == 1 ? 9 : 24;
            Style st = Real.style(27);
            for (float[] f : this.f) {
                double ph = (f[3] + age * 0.06) % 1.0, then = age - ph * span;
                if (then < 0) {
                    continue;
                }
                Vec3 at = centre(then), d = centre(then + 0.5).subtract(centre(then - 0.5));
                Vec3 r = side(d.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : d.normalize());
                double w = this.mode == 2 ? 0.1 : 1.05, sp = f[7] * w * this.s;
                c.hot(at.x + r.x * sp + Math.cos(f[0]) * this.s * 0.25 * ph, at.y + ph * this.s * 0.5 - Math.abs(f[7]) * 0.1 * this.s, at.z + r.z * sp + Math.sin(f[0]) * this.s * 0.25 * ph,
                    this.s * (this.mode == 2 ? 0.22 : 0.16 + 0.34 * ph) * f[6], f[4] + age * 0.05F, (int) f[5], (float) (0.92 - ph * 0.85), st, 0.5F, (float) (0.46 * (1 - ph)) * sat(age / 6F));
            }
        }
    }

    // ================================================================== great clock
    static final class Clock extends Obj {
        private static final int FIRST = 10, STEP = 9;
        final Vec3 n, up, right;
        final double r;
        final int strokes;

        Clock(Vec3 pos, Vec3 face, double r, int strokes, int life) {
            super(pos, life);
            this.n = face.normalize();
            boolean flat = Math.abs(this.n.y) > 0.9;
            this.up = flat ? new Vec3(0, 0, -1) : UP.subtract(this.n.scale(UP.dot(this.n))).normalize();
            this.right = this.up.cross(this.n).normalize();
            this.r = r;
            this.strokes = strokes;
        }

        /** angle of the long hand, 0 = twelve; every stroke throws it forward and it trembles */
        private double hand(float age) {
            if (this.strokes == 0) {
                return age * 0.16;
            }
            double k = Math.floor((age - FIRST) / STEP), q = age - FIRST - k * STEP, i = Mth.clamp(k + (k < 0 ? 0 : smooth(q / 2.5) + 0.22 * Math.exp(-q * 0.5) * Math.sin(q * 1.9)), 0, this.strokes);
            return (i - this.strokes) * Math.PI * 2 / this.strokes;
        }

        private Vec3 dir(double a) {
            return this.up.scale(Math.cos(a)).add(this.right.scale(Math.sin(a)));
        }

        @Override
        void solid(Ctx c) {
            float age = t(c), fade = sat(age / 8F) * sat((this.life - age) / 8F);
            double s = this.r * (0.55 + 0.45 * smooth(age / 12F)) * (1 + 0.12 * (1 - sat((this.life - age) / 8F))), turn = (1 - smooth(age / 14F)) * 1.4, lum = 0.62 + 0.38 * c.day;
            Vec3 o = this.pos.subtract(c.cam);
            Vec3 x = dir(turn + Math.PI / 2), y = dir(turn);
            boolean flat = Math.abs(this.n.y) > 0.9;
            if (flat && this.strokes > 0) {
                // the one on the ground waits until the opening shot of the caster is over
                fade *= sat((age - 20) / 8F);
                if (fade <= 0) {
                    return;
                }
            }
            final float a = fade;
            // wheels turning behind the face
            if (!flat) {
                gear(c, o.subtract(this.n.scale(0.9)).add(dir(-0.95).scale(s * 0.98)), s * 0.40, 20, age * 0.035, lum, a);
                gear(c, o.subtract(this.n.scale(1.2)).add(dir(0.85).scale(s * 1.02)), s * 0.30, 15, -age * 0.047 + 0.1, lum, a);
                gear(c, o.subtract(this.n.scale(0.9)).add(dir(2.35).scale(s * 1.0)), s * 0.36, 18, age * 0.039, lum, a);
                gear(c, o.subtract(this.n.scale(1.3)).add(dir(-2.3).scale(s * 1.02)), s * 0.27, 14, -age * 0.05, lum, a);
            }
            mesh(c, CLOCK, false, 0, (b, pt) -> card(b, pt, o, x.scale(s), y.scale(s), lum * 1.2, lum * 1.2, lum * 1.2, a * (flat ? 0.82 : 0.97)));
            // the signs of the hours light up with each stroke
            double since = this.strokes == 0 ? 30 : (age - FIRST) % STEP;
            float lit = age < FIRST || this.strokes == 0 ? 0.12F : (float) (0.16 + 0.55 * Math.exp(-since * 0.35));
            mesh(c, CLOCK, false, 1, (b, pt) -> card(b, pt, o.add(this.n.scale(0.02)), x.scale(s), y.scale(s), 0.5, 1, 0.95, lit * a));
            rim(c, o, s, lum, a);
            double m = hand(age);
            pointer(c, o.add(this.n.scale(s * 0.020)), m / 12, s * 0.50, s * 0.050, lum, a);
            pointer(c, o.add(this.n.scale(s * 0.034)), m, s * 0.80, s * 0.036, lum, a);
            pointer(c, o.add(this.n.scale(s * 0.044)), age * 0.5, s * 0.84, s * 0.010, lum * 1.3, a);
            ball(c, BRASS, o.add(this.n.scale(s * 0.03)), s * 0.055, 12, 18, 0, c.sun, 0.45F, rgb(1.2 * lum, 1.15 * lum, 1.0 * lum), a, 0, false);
        }

        private void rim(Ctx c, Vec3 o, double s, double lum, float a) {
            int seg = 96, ring = 8;
            mesh(c, BRASS, a > 0.98F, 0, (b, pt) -> {
                for (int i = 0; i < seg; i++) {
                    for (int j = 0; j < ring; j++) {
                        for (int[] q : new int[][] {{0, 0}, {0, 1}, {1, 1}, {1, 0}}) {
                            double u = (i + q[0]) * Math.PI * 2 / seg, v = (j + q[1]) * Math.PI * 2 / ring;
                            Vec3 d = dir(u), m = d.scale(Math.cos(v)).add(this.n.scale(Math.sin(v))), p = o.add(d.scale(s * 0.985)).add(m.scale(s * 0.032));
                            double l = (0.45 + 0.8 * Math.max(0, m.dot(c.sun)) + 0.2 * Math.abs(m.dot(this.n))) * lum;
                            vert(b, pt, p.x, p.y, p.z, (i + q[0]) / 8.0, (j + q[1]) / (double) ring, l * 1.15, l * 1.1, l, a);
                        }
                    }
                }
            });
        }

        /** a tapered hand with a diamond near its tip */
        private void pointer(Ctx c, Vec3 o, double ang, double len, double w, double lum, float a) {
            Vec3 d = dir(ang), s = dir(ang + Math.PI / 2);
            double[][] pr = {{-0.22, 0.9}, {-0.10, 1.5}, {0.0, 0.8}, {0.62, 0.55}, {0.72, 2.0}, {0.82, 0.5}, {1.0, 0.0}};
            mesh(c, BRASS, a > 0.98F, 0, (b, pt) -> {
                for (int i = 0; i < pr.length - 1; i++) {
                    for (int q = -1; q <= 1; q += 2) {
                        Vec3 p0 = o.add(d.scale(pr[i][0] * len)), p1 = o.add(d.scale(pr[i + 1][0] * len)), h = this.n.scale(w * 0.45);
                        double l = (q > 0 ? 1.35 : 0.85) * lum;
                        Vec3[] k = {p0.add(h), p0.add(s.scale(q * w * pr[i][1])), p1.add(s.scale(q * w * pr[i + 1][1])), p1.add(h)};
                        for (Vec3 x : k) {
                            vert(b, pt, x.x, x.y, x.z, 0.4, 0.3, l * 1.1, l * 1.05, l * 0.95, a);
                        }
                    }
                }
            });
        }

        private void gear(Ctx c, Vec3 o, double r, int teeth, double spin, double lum, float a) {
            int seg = teeth * 4;
            mesh(c, BRASS, a > 0.98F, 0, (b, pt) -> {
                for (int i = 0; i < seg; i++) {
                    double a0 = spin + i * Math.PI * 2 / seg, a1 = spin + (i + 1) * Math.PI * 2 / seg, out = r * (i % 4 < 2 ? 1 : 0.86);
                    double l = (0.55 + 0.25 * Math.sin(a0 * 2 + 1)) * lum;
                    strip(b, pt, o, a0, a1, r * 0.62, out, l, a);
                    strip(b, pt, o, a0, a1, r * 0.12, r * 0.22, l * 1.2, a);
                    // the tooth's edge gives it thickness
                    Vec3 p0 = o.add(dir(a0).scale(out)), p1 = o.add(dir(a1).scale(out)), h = this.n.scale(-r * 0.10);
                    for (Vec3 x : new Vec3[] {p0, p1, p1.add(h), p0.add(h)}) {
                        vert(b, pt, x.x, x.y, x.z, 0.5, 0.5, l * 0.6, l * 0.55, l * 0.45, a);
                    }
                }
                for (int k = 0; k < 5; k++) {
                    double q = spin + k * Math.PI * 2 / 5;
                    Vec3 d = dir(q), s = dir(q + Math.PI / 2).scale(r * 0.06), p0 = o.add(d.scale(r * 0.2)), p1 = o.add(d.scale(r * 0.65));
                    for (Vec3 x : new Vec3[] {p0.subtract(s), p0.add(s), p1.add(s), p1.subtract(s)}) {
                        vert(b, pt, x.x, x.y, x.z, 0.5, 0.2, 0.62 * lum, 0.58 * lum, 0.5 * lum, a);
                    }
                }
            });
        }

        private void strip(BufferBuilder b, boolean pt, Vec3 o, double a0, double a1, double r0, double r1, double l, float a) {
            Vec3 d0 = dir(a0), d1 = dir(a1);
            Vec3[] k = {o.add(d0.scale(r0)), o.add(d0.scale(r1)), o.add(d1.scale(r1)), o.add(d1.scale(r0))};
            for (int i = 0; i < 4; i++) {
                vert(b, pt, k[i].x, k[i].y, k[i].z, i < 2 ? 0 : 0.2, i == 0 || i == 3 ? 0 : 1, l * 1.1, l * 1.05, l, a);
            }
        }
    }
}
