package wardlights.client.render;

/**
 * A weight hanging from the belt, simulated in the world: it lags behind when the wearer starts
 * or turns, swings with gravity, and knocks against the hip and bounces off.
 * Distances are blocks, times are seconds.
 */
final class HipLanternSwing {
	private static final double LENGTH = 0.3D, GRAVITY = 32.0D;
	private static final double AIR = 0.9D, HINGE = 3.5D;   // drag against the air / friction at the belt, per second
	private static final double BOUNCE = 0.5D;              // speed kept after knocking against the hip
	private static final double HIGHEST = -0.3D;            // how high it may fly (0 = level with the belt)
	/** Resting against the waist it leans out this much (as a sine), handle toward the waist. */
	private static final double LEAN = 0.24D, UPRIGHT = Math.sqrt(1.0D - LEAN * LEAN);
	private static final double STEP = 1.0D / 120.0D;

	private boolean ready;
	private double time;
	private double ax, ay, az;          // belt position last frame
	private double px, py, pz;          // weight position
	private double vx, vy, vz;          // weight velocity
	/** Direction from the belt to the weight, in the wearer's body frame (x left, y down, z back). */
	float dirX = (float) -LEAN, dirY = (float) UPRIGHT, dirZ;

	/**
	 * @param now   game time in ticks
	 * @param a     belt position in the world
	 * @param axes  the body's x (left), y (down) and z (back) axes in the world, 3 x 3
	 */
	void update(double now, double[] a, double[] axes) {
		double dt = (now - time) / 20.0D;
		double jump = sq(a[0] - ax) + sq(a[1] - ay) + sq(a[2] - az);
		if (!ready || dt < 0.0D || dt > 0.5D || jump > 16.0D) {
			ready = true;
			time = now;
			ax = a[0];
			ay = a[1];
			az = a[2];
			px = ax - axes[0] * LEAN * LENGTH;
			py = ay - UPRIGHT * LENGTH;
			pz = az - axes[2] * LEAN * LENGTH;
			vx = vy = vz = 0.0D;
			store(axes);
			return;
		}
		if (dt < 1.0E-4D) return;       // paused, or drawn twice in one frame
		int steps = Math.max(1, (int) Math.ceil(dt / STEP));
		double h = dt / steps;
		double bx = (a[0] - ax) / dt, by = (a[1] - ay) / dt, bz = (a[2] - az) / dt;   // belt velocity
		double outX = -axes[0], outY = -axes[1], outZ = -axes[2];                     // the wearer's right
		double upX = -axes[3], upY = -axes[4], upZ = -axes[5];
		for (int i = 0; i < steps; i++) {
			ax += bx * h;
			ay += by * h;
			az += bz * h;
			vx += (-AIR * vx - HINGE * (vx - bx)) * h;
			vy += (-GRAVITY - AIR * vy - HINGE * (vy - by)) * h;
			vz += (-AIR * vz - HINGE * (vz - bz)) * h;
			px += vx * h;
			py += vy * h;
			pz += vz * h;
			double dx = px - ax, dy = py - ay, dz = pz - az;
			double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
			if (len < 1.0E-6D) {
				dx = 0.0D;
				dy = -1.0D;
				dz = 0.0D;
				len = 1.0D;
			}
			dx /= len;
			dy /= len;
			dz /= len;
			// the rope only lets it move around the belt: drop the velocity along it
			double along = (vx - bx) * dx + (vy - by) * dy + (vz - bz) * dz;
			vx -= along * dx;
			vy -= along * dy;
			vz -= along * dz;
			double side = dx * outX + dy * outY + dz * outZ;
			if (side < LEAN) {        // touching the hip
				double in = (vx - bx) * outX + (vy - by) * outY + (vz - bz) * outZ;
				if (in < 0.0D) {
					in *= 1.0D + BOUNCE;
					vx -= in * outX;
					vy -= in * outY;
					vz -= in * outZ;
				}
				double push = LEAN - side;
				dx += push * outX;
				dy += push * outY;
				dz += push * outZ;
			}
			double high = dx * upX + dy * upY + dz * upZ;
			if (high > HIGHEST) {
				double in = (vx - bx) * upX + (vy - by) * upY + (vz - bz) * upZ;
				if (in > 0.0D) {
					vx -= in * upX;
					vy -= in * upY;
					vz -= in * upZ;
				}
				double push = HIGHEST - high;
				dx += push * upX;
				dy += push * upY;
				dz += push * upZ;
			}
			len = LENGTH / Math.sqrt(dx * dx + dy * dy + dz * dz);
			px = ax + dx * len;
			py = ay + dy * len;
			pz = az + dz * len;
		}
		time = now;
		store(axes);
	}

	private void store(double[] axes) {
		double dx = (px - ax) / LENGTH, dy = (py - ay) / LENGTH, dz = (pz - az) / LENGTH;
		dirX = (float) (dx * axes[0] + dy * axes[1] + dz * axes[2]);
		dirY = (float) (dx * axes[3] + dy * axes[4] + dz * axes[5]);
		dirZ = (float) (dx * axes[6] + dy * axes[7] + dz * axes[8]);
	}

	private static double sq(double v) {
		return v * v;
	}
}
