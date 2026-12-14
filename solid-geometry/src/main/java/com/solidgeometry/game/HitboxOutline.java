package com.solidgeometry.game;

import godot.annotation.Register;
import godot.annotation.Script;
import godot.api.*;
import godot.core.Color;
import godot.core.Vector3;

@Script
public class HitboxOutline extends MeshInstance3D {

	private static final double OUTLINE_PADDING = 1.002; // Prevents z-fighting with player mesh

	@Register
	@Override
	public void _ready() {
		if (getParent() instanceof CollisionShape3D collisionShape
				&& collisionShape.getShape() instanceof BoxShape3D boxShape) {
			buildWireframe(boxShape.getSize());
		}
	}

	private void buildWireframe(Vector3 size) {
		double hx = size.getX() / 2.0;
		double hy = size.getY() / 2.0;
		double hz = size.getZ() / 2.0;

		Vector3 p000 = new Vector3(-hx, -hy, -hz);
		Vector3 p001 = new Vector3(-hx, -hy,  hz);
		Vector3 p010 = new Vector3(-hx,  hy, -hz);
		Vector3 p011 = new Vector3(-hx,  hy,  hz);
		Vector3 p100 = new Vector3( hx, -hy, -hz);
		Vector3 p101 = new Vector3( hx, -hy,  hz);
		Vector3 p110 = new Vector3( hx,  hy, -hz);
		Vector3 p111 = new Vector3( hx,  hy,  hz);

		StandardMaterial3D mat = new StandardMaterial3D();
		mat.setShadingMode(BaseMaterial3D.ShadingMode.UNSHADED);
		mat.setAlbedo(new Color(1.0f, 1.0f, 1.0f, 1.0f));

		ImmediateMesh immediateMesh = new ImmediateMesh();
		immediateMesh.surfaceBegin(Mesh.PrimitiveType.LINES, mat);

		// Bottom square
		addEdge(immediateMesh, p000, p100);
		addEdge(immediateMesh, p100, p101);
		addEdge(immediateMesh, p101, p001);
		addEdge(immediateMesh, p001, p000);

		// Top square
		addEdge(immediateMesh, p010, p110);
		addEdge(immediateMesh, p110, p111);
		addEdge(immediateMesh, p111, p011);
		addEdge(immediateMesh, p011, p010);

		// Vertical pillars
		addEdge(immediateMesh, p000, p010);
		addEdge(immediateMesh, p100, p110);
		addEdge(immediateMesh, p101, p111);
		addEdge(immediateMesh, p001, p011);

		immediateMesh.surfaceEnd();

		setMesh(immediateMesh);
		setCastShadowsSetting(GeometryInstance3D.ShadowCastingSetting.OFF);
		setScale(new Vector3(OUTLINE_PADDING, OUTLINE_PADDING, OUTLINE_PADDING));
	}

	private void addEdge(ImmediateMesh mesh, Vector3 a, Vector3 b) {
		mesh.surfaceAddVertex(a);
		mesh.surfaceAddVertex(b);
	}

	public void updateHeightRatio(double ratio) {
		setScale(new Vector3(OUTLINE_PADDING, OUTLINE_PADDING * ratio, OUTLINE_PADDING));
	}
}
