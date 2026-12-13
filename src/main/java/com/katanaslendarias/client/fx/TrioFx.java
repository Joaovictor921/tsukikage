package com.katanaslendarias.client.fx;

import static com.katanaslendarias.client.fx.Real.*;

import com.mojang.blaze3d.vertex.BufferBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Effects of 1.7.0: brush strokes, threads, constellation and comets, the mirror of Yata and black flames. */
final class TrioFx {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private TrioFx() {
    }

    private static float sat(double v) {
        return (float) Mth.clamp(v, 0, 1);
    }

    private static double smooth(double x) {
        x = Mth.clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    private static Vec3 side(Vec3 d) {
        Vec3 s = d.cross(UP);
        return s.lengthSqr() < 1.0E-5 ? new Vec3(1, 0, 0) : s.normalize();
    }

    private static float[][] seeds(RandomSource rnd, int n) {
        float[][] o = new float[n][];
        for (int i = 0; i < n; i++) {
            o[i] = new float[] {rnd.nextFloat() * Mth.TWO_PI, rnd.nextFloat() * Mth.TWO_PI, (float) Math.sqrt(rnd.nextFloat()), rnd.nextFloat(), rnd.nextFloat() * Mth.TWO_PI,
                rnd.nextInt(16), 0.7F + rnd.nextFloat() * 0.65F, (float) rnd.nextGaussian()};
        }
        return o;
    }

    /** a soft round light facing the camera */
    private static void glow(BufferBuilder b, boolean pt, Ctx c, Vec3 p, double s, double r, double g, double bl, double a) {
        Vec3 x = c.left.scale(s), y = c.up.scale(s);
        for (int[] q : new int[][] {{1, 1}, {1, -1}, {-1, -1}, {-1, 1}}) {
            vert(b, pt, p.x + x.x * q[0] + y.x * q[1], p.y + x.y * q[0] + y.y * q[1], p.z + x.z * q[0] + y.z * q[1], 0.5625 - q[0] * 0.06, 0.125 - q[1] * 0.12, r, g, bl, a);
        }
    }

    /** a thin flat line that always faces the camera; camera space */
    private static void line(BufferBuilder b, boolean pt, Vec3 p, Vec3 q, double w, double r, double g, double bl, double a0, double a1) {
        Vec3 d = q.subtract(p), n = d.cross(p.add(q).scale(0.5));
        n = n.lengthSqr() < 1.0E-8 ? side(d) : n.normalize();
        Vec3 s = n.scale(w);
        vert(b, pt, p.x - s.x, p.y - s.y, p.z - s.z, 0.5625, 0.125, r, g, bl, a0);
        vert(b, pt, p.x + s.x, p.y + s.y, p.z + s.z, 0.5625, 0.125, r, g, bl, a0);
        vert(b, pt, q.x + s.x, q.y + s.y, q.z + s.z, 0.5625, 0.125, r, g, bl, a1);
        vert(b, pt, q.x - s.x, q.y - s.y, q.z - s.z, 0.5625, 0.125, r, g, bl, a1);
    }

    // ================================================================== ink
    static final class Ink extends Obj {
        final Vec3 to;
        final double a;
        final int mode;
        final float[][] f;

        /** mode 0: a circle of radius a around the normal `to`; 1: a stroke to `to` of width a; 2: a splash of radius a */
        Ink(Vec3 pos, Vec3 to, double a, int mode, int life) {
            super(pos, life);
            this.to = to;
            this.a = a;
            this.mode = mode;
            this.f = seeds(rnd, mode == 2 ? (int) Mth.clamp(40 + a * 30, 40, 420) : 46);
        }

        private double drawn(float age) {
            return 1 - Math.pow(1 - sat(age / (this.mode == 0 ? this.a > 8 ? 34.0 : 11.0 : 7.0)), 2.2);
        }

        @Override
        void solid(Ctx c) {
            float age = t(c);
            double k = drawn(age);
            float out = sat((this.life - age) / 16F);
            if (this.mode == 2 || k < 0.02) {
                return;
            }
            int n = this.mode == 0 ? 90 : 34;
            Vec3 o = this.pos.subtract(c.cam);
            mesh(c, INK, false, 0, (b, pt) -> {
                Vec3 pa = null, pb = null;
                double u0 = 0;
                Vec3 nn = this.mode == 0 ? this.to.normalize() : UP, e1 = side(nn), e2 = nn.cross(e1);
                double turn = this.f[0][0];
                for (int i = 0; i <= n; i++) {
                    double u = i / (double) n * k, w = (0.35 + 0.65 * Math.sin(Math.PI * Math.min(1, u * 1.15 + 0.12))) * (1 + 0.10 * Math.sin(u * 31 + turn));
                    Vec3 p, s;
                    if (this.mode == 0) {
                        // almost a circle: it begins thick, thins out and never quite closes
                        double ang = turn + u * Math.PI * 2 * 0.96, r = this.a * (1 + 0.035 * Math.sin(u * 5 + turn));
                        Vec3 d = e1.scale(Math.cos(ang)).add(e2.scale(Math.sin(ang)));
                        p = o.add(d.scale(r));
                        s = d.scale(this.a * 0.15 * w);
                    } else {
                        Vec3 d = this.to.subtract(this.pos);
                        Vec3 bend = side(d.normalize()).scale(Math.sin(u * Math.PI) * d.length() * 0.06 * Math.sin(turn));
                        p = o.add(d.scale(u)).add(bend);
                        Vec3 q = d.cross(p);
                        s = (q.lengthSqr() < 1.0E-6 ? UP : q.normalize()).scale(this.a * 0.62 * w);
                    }
                    Vec3 x = p.add(s), y = p.subtract(s);
                    if (pa != null) {
                        vert(b, pt, pa.x, pa.y, pa.z, u0, 0, 1, 1, 1, out);
                        vert(b, pt, pb.x, pb.y, pb.z, u0, 1, 1, 1, 1, out);
                        vert(b, pt, y.x, y.y, y.z, u, 1, 1, 1, 1, out);
                        vert(b, pt, x.x, x.y, x.z, u, 0, 1, 1, 1, out);
                    }
                    pa = x;
                    pb = y;
                    u0 = u;
                }
            });
        }

        @Override
        void volume(Ctx c) {
            float age = t(c), out = sat((this.life - age) / 14F);
            if (this.mode == 2) {
                double q = 1 - Math.exp(-age * 0.22);
                for (int i = 0; i < this.f.length; i++) {
                    float[] f = this.f[i];
                    double el = Math.asin(f[3]), d = this.a * q * (0.25 + 0.85 * f[2]);
                    boolean drop = i % 2 == 0;
                    double x = this.pos.x + Math.cos(f[0]) * Math.cos(el) * d, z = this.pos.z + Math.sin(f[0]) * Math.cos(el) * d, y = this.pos.y + Math.sin(el) * d * 0.9 - (drop ? 0.012 * age * age : 0);
                    if (drop && y < this.pos.y - this.a * 0.5 - 1) {
                        continue;
                    }
                    float g = 0.012F + 0.03F * f[3];
                    c.puff(x, y, z, drop ? this.a * 0.022 * f[6] + 0.03 : this.a * (0.12 + 0.13 * q) * f[6], f[4] + age * 0.02F, (int) f[5], false, g, g, g * 1.3F, (drop ? 0.95F : 0.72F * (1 - 0.45F * sat(age / this.life))) * out);
                }
                return;
            }
            // drops falling from the wet stroke
            double k = drawn(age);
            for (float[] f : this.f) {
                double since = age - f[3] * 12;
                if (f[3] > k || since < 0 || since > 26) {
                    continue;
                }
                Vec3 p;
                if (this.mode == 0) {
                    double ang = this.f[0][0] + f[3] * Math.PI * 1.92;
                    Vec3 nn = this.to.normalize(), e1 = side(nn), e2 = nn.cross(e1);
                    p = this.pos.add(e1.scale(Math.cos(ang) * this.a * (1 + f[7] * 0.06))).add(e2.scale(Math.sin(ang) * this.a * (1 + f[7] * 0.06)));
                } else {
                    p = this.pos.add(this.to.subtract(this.pos).scale(f[3])).add(0, f[7] * this.a * 0.25, 0);
                }
                c.puff(p.x, p.y - 0.012 * since * since, p.z, 0.05 + 0.05 * f[6], f[4], (int) f[5], false, 0.015F, 0.015F, 0.025F, 0.9F * out);
            }
        }
    }

    // ================================================================== red threads
    static final class Threads extends Obj {
        final double a, h;
        final float[][] f;
        final boolean cocoon;

        /** a = radius of what is bound, h = height from which the threads come (0 = only wrapped) */
        Threads(Vec3 pos, double a, double h, int life) {
            super(pos, life);
            this.a = a;
            this.h = h;
            this.cocoon = a < 3;
            this.f = seeds(rnd, this.cocoon ? h > 0 ? 7 : 0 : 84);
        }

        @Override
        void solid(Ctx c) {
            float age = t(c);
            double grow = smooth(age / 12F), snap = sat((age - (this.life - 10)) / 10F);
            float al = sat((this.life - age) / 8F);
            Vec3 o = this.pos.subtract(c.cam);
            List<Vec3[]> l = new ArrayList<>();
            for (int i = 0; i < this.f.length; i++) {
                float[] q = this.f[i];
                Vec3 from, to;
                if (this.cocoon) {
                    from = o.add(Math.cos(q[0]) * this.h * 0.28, this.h, Math.sin(q[0]) * this.h * 0.28);
                    to = o.add(Math.cos(q[1]) * this.a * 0.4, (q[3] - 0.5) * this.a, Math.sin(q[1]) * this.a * 0.4);
                } else if (i % 3 == 0) {
                    // the web between the ground and the sky
                    from = o.add(Math.cos(q[0]) * this.a, -6 + q[3] * 2, Math.sin(q[0]) * this.a);
                    to = o.add(Math.cos(q[0] + 2.2) * this.a * 0.8, this.h * (0.25 + 0.4 * q[2]), Math.sin(q[0] + 2.2) * this.a * 0.8);
                } else {
                    from = o.add(Math.cos(q[0]) * this.a * 0.7, this.h, Math.sin(q[0]) * this.a * 0.7);
                    to = o.add(Math.cos(q[1]) * this.a * (0.4 + 0.6 * q[2]), -5.5, Math.sin(q[1]) * this.a * (0.4 + 0.6 * q[2]));
                }
                to = from.lerp(to, grow);
                double sag = (1 - grow) * 2.5 + 0.10 * Math.sin(age * 1.7 + q[4]) + snap * snap * 5;
                Vec3 sw = new Vec3(Math.cos(q[4]), -0.6, Math.sin(q[4])).scale(sag);
                Vec3[] p = new Vec3[9];
                for (int k = 0; k < 9; k++) {
                    double u = k / 8.0;
                    p[k] = from.lerp(to, snap > 0 ? u * (1 - 0.6 * snap) : u).add(sw.scale(4 * u * (1 - u))).add(snap > 0 ? new Vec3(Math.sin(u * 14 + q[4]), 0, Math.cos(u * 14 + q[4])).scale(snap * 0.5 * u) : Vec3.ZERO);
                }
                l.add(p);
            }
            if (this.cocoon) {
                // wound around the body
                for (int i = 0; i < 9; i++) {
                    Vec3[] p = new Vec3[19];
                    double y = (i / 8.0 - 0.5) * this.a * 2.1, tilt = Math.sin(i * 2.3) * 0.35, r = this.a * (0.62 + 0.10 * Math.sin(i * 1.7)) * (1.5 - 0.5 * grow) + snap * 1.4;
                    for (int k = 0; k < 19; k++) {
                        double g = k / 18.0 * Math.PI * 2 * grow + i;
                        p[k] = o.add(Math.cos(g) * r, y + Math.sin(g) * tilt * r, Math.sin(g) * r);
                    }
                    l.add(p);
                }
            }
            double w = this.cocoon ? 0.006 : 0.009;
            for (int pass = 0; pass < 2; pass++) {
                final int ps = pass;
                mesh(c, PUFFS, false, pass, (b, pt) -> {
                    for (Vec3[] p : l) {
                        for (int k = 0; k < p.length - 1; k++) {
                            // a thread stays a thread: a hair wide close to the lens, just visible far away
                            double d0 = p[k].length(), d1 = p[k + 1].length(), z = w + Math.min(d0, d1) * 0.0013;
                            double a0 = al * Mth.clamp((d0 - 1) / 5, 0, 1), a1 = al * Mth.clamp((d1 - 1) / 5, 0, 1), m = 0.72 + 0.28 * Math.sin(k * 1.9 + p[0].x * 3);
                            line(b, pt, p[k], p[k + 1], ps == 0 ? z : z * 2.4, ps == 0 ? 0.74 * m : 0.8, ps == 0 ? 0.015 : 0.03, ps == 0 ? 0.05 * m : 0.06, ps == 0 ? a0 : a0 * 0.16, ps == 0 ? a1 : a1 * 0.16);
                        }
                    }
                });
            }
        }
    }

    // ================================================================== constellation
    static final class Stars extends Obj {
        /** the bow of the hunter: nodes in a unit square, then the lines between them in the order they are drawn */
        private static final double[][] NODE = {{-0.95, 0.10}, {-0.62, 0.22}, {-0.30, 0.06}, {0.02, 0.18}, {0.34, 0.04}, {0.70, 0.12}, {0.98, 0.02}, {-0.42, 0.78}, {-0.12, 0.60}, {0.16, 0.86}, {-0.48, -0.62}, {-0.16, -0.40}, {0.14, -0.72}, {0.62, 0.52}, {0.66, -0.40}};
        private static final int[][] EDGE = {{0, 1}, {1, 2}, {2, 3}, {3, 4}, {4, 5}, {5, 6}, {7, 8}, {8, 3}, {8, 9}, {2, 11}, {10, 11}, {11, 12}, {13, 5}, {5, 14}, {9, 13}, {12, 14}, {7, 1}, {10, 0}};
        final Vec3 dir;
        final double r;
        final int finale;
        final float[][] f;

        Stars(Vec3 pos, Vec3 dir, double r, int finale, int life) {
            super(pos, life);
            this.dir = dir.normalize();
            this.r = r;
            this.finale = finale;
            this.f = seeds(rnd, 260);
            NightSky.begin(finale);
        }

        private Vec3 node(int i) {
            Vec3 x = side(this.dir), y = UP.scale(0.80).subtract(this.dir.scale(0.60));
            return this.pos.add(x.scale(NODE[i][0] * this.r)).add(y.scale(NODE[i][1] * this.r * 0.72));
        }

        @Override
        void solid(Ctx c) {
            float age = t(c), out = sat((this.life - age) / 24F);
            mesh(c, PUFFS, false, 1, (b, pt) -> {
                // dust of the milky way behind the figure
                Vec3 x = side(this.dir), y = UP.scale(0.80).subtract(this.dir.scale(0.60));
                for (float[] q : this.f) {
                    double u = (q[3] * 2 - 1) * 1.5, v = q[7] * 0.24 + u * 0.25, tw = 0.45 + 0.55 * Math.abs(Math.sin(age * 0.08 * q[6] + q[0]));
                    Vec3 p = this.pos.add(x.scale(u * this.r)).add(y.scale(v * this.r)).add(this.dir.scale(6)).subtract(c.cam);
                    glow(b, pt, c, p, 0.14 + 0.34 * q[2] * q[2] * q[2], 0.75 + 0.25 * q[2], 0.86, 1, tw * out * sat(age / 30F) * 0.9);
                }
                for (int i = 0; i < NODE.length; i++) {
                    double on = smooth((age - 8 - i * 4) / 8F), tw = 1 + 0.18 * Math.sin(age * 0.3 + i * 2);
                    if (on <= 0) {
                        continue;
                    }
                    Vec3 p = node(i).subtract(c.cam);
                    glow(b, pt, c, p, 3.1 * tw * on, 0.28, 0.45, 1, 0.65 * out * on);
                    glow(b, pt, c, p, 1.0 * tw * on, 0.95, 0.98, 1, out * on);
                    // four thin rays
                    for (Vec3 d : new Vec3[] {c.left, c.up}) {
                        line(b, pt, p.subtract(d.scale(4.6 * tw * on)), p, 0.07, 0.7, 0.85, 1, 0, 0.9 * out);
                        line(b, pt, p, p.add(d.scale(4.6 * tw * on)), 0.07, 0.7, 0.85, 1, 0.9 * out, 0);
                    }
                }
                for (int i = 0; i < EDGE.length; i++) {
                    double on = smooth((age - 30 - i * 4) / 6F);
                    if (on <= 0) {
                        continue;
                    }
                    Vec3 p = node(EDGE[i][0]).subtract(c.cam), q = node(EDGE[i][1]).subtract(c.cam), e = p.lerp(q, on);
                    line(b, pt, p, e, 0.10, 0.65, 0.82, 1, 0.85 * out, 0.85 * out);
                    line(b, pt, p, e, 0.42, 0.18, 0.35, 1, 0.35 * out, 0.35 * out);
                }
            });
        }
    }

    // ================================================================== comet
    static final class Comet extends Obj {
        final Vec3 to;
        final double s;
        final float[][] f;

        Comet(Vec3 pos, Vec3 to, double s, int life) {
            super(pos, life);
            this.to = to;
            this.s = s;
            this.f = seeds(rnd, s > 3 ? 420 : 70);
        }

        private Vec3 at(double age) {
            double k = Mth.clamp(age / this.life, 0, 1);
            return this.pos.lerp(this.to, this.s > 3 ? Math.pow(k, 1.5) : k);
        }

        @Override
        void solid(Ctx c) {
            float age = t(c);
            Vec3 p = at(age).subtract(c.cam);
            if (this.s > 3) {
                ball(c, PLASMA, p, this.s * 0.8, 30, 60, age * 0.04F, null, 1, rgb(0.72, 0.86, 1), 1, 0, false);
                ball(c, PLASMA, p, this.s * 0.83, 30, 60, -age * 0.05F, null, 1, rgb(0.8, 0.92, 1), 1, 1, true);
            }
            mesh(c, PUFFS, false, 1, (b, pt) -> {
                glow(b, pt, c, p, this.s * 2.6, 0.3, 0.5, 1, 0.75);
                glow(b, pt, c, p, this.s * 0.9, 1, 1, 1, 1);
                Vec3 back = at(age - this.life * 0.45).subtract(c.cam);
                line(b, pt, p, back, this.s * 0.30, 0.55, 0.78, 1, 0.85, 0);
                line(b, pt, p, back, this.s * 0.10, 1, 1, 1, 1, 0);
            });
        }

        @Override
        void volume(Ctx c) {
            float age = t(c);
            for (float[] f : this.f) {
                double ph = (f[3] + age * 0.09) % 1.0, then = age - ph * this.life * 0.5;
                if (then < 0) {
                    continue;
                }
                Vec3 p = at(then);
                double r = this.s * (0.35 + ph * 0.9) * f[2];
                float k = (float) (1 - ph);
                c.puff(p.x + Math.cos(f[0]) * r, p.y + Math.sin(f[1]) * r, p.z + Math.sin(f[0]) * r, this.s * (0.35 + 0.5 * ph) * f[6], f[4] + age * 0.04F, (int) f[5], true, 0.45F + 0.5F * k, 0.66F + 0.32F * k, 1, 0.5F * k);
            }
        }
    }

    // ================================================================== mirror of Yata
    private static Entity entity(int id) {
        var l = Minecraft.getInstance().level;
        return l == null ? null : l.getEntity(id);
    }

    static final class Mirror extends Obj {
        final int id;
        final double r;

        Mirror(Vec3 pos, int id, double r, int life) {
            super(pos, life);
            this.id = id;
            this.r = r;
        }

        @Override
        void solid(Ctx c) {
            Entity e = entity(this.id);
            if (e == null) {
                return;
            }
            float age = t(c), on = sat(age / 6F) * sat((this.life - age) / 8F);
            Vec3 f = Vec3.directionFromRotation(0, e.getViewYRot(c.partial)), s = new Vec3(-f.z, 0, f.x);
            Vec3 base = e.getPosition(c.partial).add(0, 1.15 + 0.05 * Math.sin(age * 0.12), 0).subtract(c.cam);
            // the great mirror in front and two small ones on the flanks
            Minecraft mc = Minecraft.getInstance();
            boolean own = e == mc.player, inside = own && mc.options.getCameraType().isFirstPerson();
            for (int i = -1; i <= 1; i++) {
                if (i == 0 && inside) {
                    // never in the way of your own eyes
                    continue;
                }
                double ang = i * 1.35, rr = this.r * (i == 0 ? 1 : 0.62) * (0.4 + 0.6 * on);
                Vec3 n = f.scale(Math.cos(ang)).add(s.scale(Math.sin(ang))), x = new Vec3(-n.z, 0, n.x), o = base.add(n.scale(1.55));
                Vec3 q = x.scale(Math.cos(age * 0.02)).add(UP.scale(Math.sin(age * 0.02))), y = n.cross(q);
                for (int pass = 0; pass < 2; pass++) {
                    final double al = pass == 0 ? (own ? 0.72 : 0.92) * on : on * (0.04 + 0.40 * Math.pow(Math.max(0, Math.sin(age * 0.11 + i)), 12));
                    mesh(c, MIRROR, false, pass, (b, pt) -> {
                        for (int[] k : new int[][] {{-1, 1}, {-1, -1}, {1, -1}, {1, 1}}) {
                            vert(b, pt, o.x + q.x * rr * k[0] + y.x * rr * k[1], o.y + q.y * rr * k[0] + y.y * rr * k[1], o.z + q.z * rr * k[0] + y.z * rr * k[1], (k[0] + 1) / 2.0, (1 - k[1]) / 2.0, 1, 1, 1, al);
                        }
                    });
                }
                mesh(c, PUFFS, false, 1, (b, pt) -> glow(b, pt, c, o, rr * 1.9, 1, 0.72, 0.25, 0.09 * on));
            }
        }
    }

    // ================================================================== black flames
    static final class DarkFire extends Obj {
        final int id;
        final double r;
        final float[][] f;
        private Vec3 at;
        private double h = 1.8;

        DarkFire(Vec3 pos, int id, double r, int life) {
            super(pos, life);
            this.id = id;
            this.r = r;
            this.at = pos;
            this.f = seeds(rnd, 150);
        }

        @Override
        void volume(Ctx c) {
            Entity e = entity(this.id);
            if (e != null && e.isAlive()) {
                this.at = e.getPosition(c.partial);
                this.h = e.getBbHeight();
            } else if (this.age < this.life - 12) {
                this.age = this.life - 12;
            }
            float age = t(c), in = sat(age / 8F) * sat((this.life - age) / 12F);
            for (int i = 0; i < this.f.length; i++) {
                float[] q = this.f[i];
                double ph = (q[3] + age * (0.035 + 0.02 * q[2])) % 1.0, a = q[0] + ph * 1.6, d = this.r * (0.25 + 0.75 * q[2]) * (1 - 0.75 * ph * ph);
                double y = this.h * (-0.05 + 1.55 * ph), s = this.r * (0.46 - 0.30 * ph) * q[6];
                boolean rim = i % 5 == 0;
                // black tongues, a thin dark red heart between them
                c.puff(this.at.x + Math.cos(a) * d, this.at.y + y, this.at.z + Math.sin(a) * d, rim ? s * 0.6 : s, q[4] + age * 0.06F, (int) q[5], true, rim ? 0.62F : 0.02F, rim ? 0.02F : 0.005F, rim ? 0.10F : 0.03F,
                    (float) (Math.sin(Math.PI * Math.min(1, ph + 0.1)) * (rim ? 0.55 : 0.9)) * in);
            }
        }
    }
}
