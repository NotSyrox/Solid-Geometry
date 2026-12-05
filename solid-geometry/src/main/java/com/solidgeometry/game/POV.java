package com.solidgeometry.game;

import static com.solidgeometry.game.Player.DEFAULT_DISTANCE_FOV;

public enum POV {
	FIRST_PERSON(0D, 0),
	SECOND_PERSON(-DEFAULT_DISTANCE_FOV, Math.toRadians(180.0)),
	THIRD_PERSON(DEFAULT_DISTANCE_FOV, 0);

	public final double springLength;
	public final double cameraRotationAngle;

	POV(double springLength, double cameraRotationAngle) {
		this.springLength = springLength;
		this.cameraRotationAngle = cameraRotationAngle;
	}

	public POV next() {
		POV[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}
}