package com.solidgeometry.game;

import godot.annotation.Export;
import godot.annotation.Register;
import godot.annotation.Script;
import godot.api.Control;
import godot.core.Color;
import godot.core.Vector2;

@Script
public class Crosshair extends Control {

	@Export
	public float dotRadius = 1F;

	@Export
	public Color dotColor = Color.Companion.getWhite();

	@Register
	@Override
	public void _draw() {
		Vector2 center = getSize().times(0.5);
		drawCircle(center, dotRadius, dotColor);
	}
}
