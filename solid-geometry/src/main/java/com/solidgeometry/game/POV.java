package com.solidgeometry.game;

import static com.solidgeometry.game.Player.DEFAULT_DISTANCE_FOV;

public enum POV {
	FIRST_PERSON(0D, 0, true),
	SECOND_PERSON(-DEFAULT_DISTANCE_FOV, Math.toRadians(180.0), false),
	THIRD_PERSON(DEFAULT_DISTANCE_FOV, 0, false);

	public final double springLength;
	public final double cameraRotationAngle;
	public final boolean showCrosshair;

	POV(double springLength, double cameraRotationAngle, boolean showCrosshair) {
		this.springLength = springLength;
		this.cameraRotationAngle = cameraRotationAngle;
		this.showCrosshair = showCrosshair;
	}

	public POV next() {
		POV[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}
}