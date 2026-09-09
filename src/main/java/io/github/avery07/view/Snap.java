package io.github.avery07.view;

import io.github.avery07.geometry.Rect;
import io.github.avery07.geometry.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Stateless snapping for a moving bounding box, in one coordinate space. Grid lines and the
 * edges/centres of neighbouring boxes are pooled into a single set of candidate targets, and each
 * axis independently takes the <em>nearest</em> candidate — so grid and object snapping never fight,
 * and there is no hysteresis: a box snaps only while a target is within tolerance and moves freely
 * the instant it isn't. The grid always offers its nearest line as a candidate (it has no tolerance
 * cap); object edges compete only when within {@code tol}. Object matches also report a guide
 * segment to draw; grid matches don't (the grid is already visible).
 *
 * <p>A single point is just a degenerate box (min == max), so the same call snaps drawn/edited
 * points too.
 */
public final class Snap {

    /** A segment marking an object alignment, drawn as a thin guide line. */
    public record Guide(Vec2 a, Vec2 b) {
    }

    /** The nudge to apply to the mover ({@code dx}, {@code dy}) plus any object-alignment guides. */
    public record Result(double dx, double dy, List<Guide> guides) {
        public boolean snapped() {
            return dx != 0 || dy != 0;
        }
    }

    /** The winning candidate for one axis: its nudge, the target line, and the matched peer (null for grid). */
    private record Axis(double delta, double target, Rect peer) {
    }

    private Snap() {
    }

    /**
     * @param m        the mover's proposed bounding box
     * @param peers    bounding boxes to align against (object snapping)
     * @param gridStep grid spacing, or {@code <= 0} for no grid
     * @param tol      object-match tolerance, in the same units as the boxes
     * @param gridOn   whether grid lines are candidates
     * @param objectOn whether peer edges/centres are candidates
     */
    public static Result snap(Rect m, List<Rect> peers, double gridStep, double tol,
                              boolean gridOn, boolean objectOn) {
        Axis ax = bestAxis(m.minX(), (m.minX() + m.maxX()) / 2, m.maxX(),
                peers, true, gridStep, tol, gridOn, objectOn);
        Axis ay = bestAxis(m.minY(), (m.minY() + m.maxY()) / 2, m.maxY(),
                peers, false, gridStep, tol, gridOn, objectOn);

        Rect ms = new Rect(m.minX() + ax.delta(), m.minY() + ay.delta(),
                m.maxX() + ax.delta(), m.maxY() + ay.delta());
        List<Guide> guides = new ArrayList<>(2);
        if (ax.peer() != null) { // vertical guide down the matched x
            double y0 = Math.min(ms.minY(), ax.peer().minY());
            double y1 = Math.max(ms.maxY(), ax.peer().maxY());
            guides.add(new Guide(new Vec2(ax.target(), y0), new Vec2(ax.target(), y1)));
        }
        if (ay.peer() != null) { // horizontal guide across the matched y
            double x0 = Math.min(ms.minX(), ay.peer().minX());
            double x1 = Math.max(ms.maxX(), ay.peer().maxX());
            guides.add(new Guide(new Vec2(x0, ay.target()), new Vec2(x1, ay.target())));
        }
        return new Result(ax.delta(), ay.delta(), guides);
    }

    private static Axis bestAxis(double min, double mid, double max, List<Rect> peers,
                                 boolean xAxis, double gridStep, double tol,
                                 boolean gridOn, boolean objectOn) {
        double[] movers = {min, mid, max};
        double bestAbs = Double.MAX_VALUE;
        double delta = 0;
        double target = 0;
        Rect peer = null;

        if (objectOn) {
            for (Rect o : peers) {
                double[] targets = xAxis
                        ? new double[]{o.minX(), (o.minX() + o.maxX()) / 2, o.maxX()}
                        : new double[]{o.minY(), (o.minY() + o.maxY()) / 2, o.maxY()};
                for (double t : targets) {
                    for (double f : movers) {
                        double d = t - f;
                        if (Math.abs(d) <= tol && Math.abs(d) < bestAbs) {
                            bestAbs = Math.abs(d);
                            delta = d;
                            target = t;
                            peer = o;
                        }
                    }
                }
            }
        }
        if (gridOn && gridStep > 0) { // the grid snaps the box's min corner to its nearest line
            double line = Math.round(min / gridStep) * gridStep;
            double d = line - min;
            if (Math.abs(d) < bestAbs) {
                delta = d;
                target = line;
                peer = null; // grid wins: no guide
            }
        }
        return new Axis(delta, target, peer);
    }
}
