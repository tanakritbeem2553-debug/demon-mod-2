package com.demonawakening.client;

import com.demonawakening.DemonAwakening;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;
import java.util.UUID;

/** เอฟเฟกต์ภาพ: ออร่าเปลวไฟ-หมอกแดง, วงเวทที่พื้น, ดวงตาปีศาจเหนือหัว */
public final class DemonEffects {
	private DemonEffects() {}

	private static final Random RNG = new Random();

	private static final DustParticleEffect FLAME_DEEP = new DustParticleEffect(new Vector3f(0.65f, 0.00f, 0.02f), 0.9f);
	private static final DustParticleEffect BEAM       = new DustParticleEffect(new Vector3f(0.80f, 0.03f, 0.06f), 0.5f);
	private static final DustParticleEffect RING       = new DustParticleEffect(new Vector3f(1.00f, 0.72f, 0.72f), 0.45f);

	private static final Identifier EYE_SMALL = new Identifier(DemonAwakening.MOD_ID, "textures/gui/eye_small.png");
	private static final Identifier CIRCLE    = new Identifier(DemonAwakening.MOD_ID, "textures/gui/magic_circle.png");

	/** ออร่าตามรูปอ้างอิง: หมอกแดงที่พื้น + ลำแสงแดงตั้งขึ้น + เปลวไฟลายคลื่น + ประกายไฟลอย + วงโคจรบางๆ */
	public static void aura(ClientWorld w, PlayerEntity p, int t) {
		double px = p.getX(), py = p.getY(), pz = p.getZ();

		// 1) หมอกแดงลอยต่ำที่พื้น
		for (int k = 0; k < 5; k++) {
			double a = RNG.nextDouble() * Math.PI * 2, r = RNG.nextDouble() * 1.8;
			w.addParticle(ParticleTypes.AMBIENT_ENTITY_EFFECT, px + Math.cos(a) * r, py + 0.08 + RNG.nextDouble() * 0.45, pz + Math.sin(a) * r, 0.85, 0.05, 0.05);
		}

		// 2) ลำแสงแดงบางๆ พุ่งตั้งขึ้นจากพื้น (เหมือนม่านแสงในรูป)
		if (t % 2 == 0) {
			double a = RNG.nextDouble() * Math.PI * 2, r = 0.5 + RNG.nextDouble() * 1.2;
			double bx = px + Math.cos(a) * r, bz = pz + Math.sin(a) * r;
			double h = 2.5 + RNG.nextDouble() * 2.5;
			for (double y = 0.2; y < h; y += 0.22)
				w.addParticle(BEAM, bx + (RNG.nextDouble() - 0.5) * 0.04, py + y, bz + (RNG.nextDouble() - 0.5) * 0.04, 0, 0, 0);
		}

		// 3) เปลวไฟลายคลื่นพลิ้วขึ้นด้านบน (เหมือนเปลวแดงด้านหลังเงาในรูป)
		for (int k = 0; k < 2; k++) {
			double a = RNG.nextDouble() * Math.PI * 2, r = 0.3 + RNG.nextDouble() * 0.8;
			double ph = RNG.nextDouble() * 6.28;
			double rx = Math.cos(a), rz = Math.sin(a), lx = -rz, lz = rx;   // ทิศออกจากตัว / ทิศขวาง
			for (int i = 0; i < 14; i++) {
				double y = 0.1 + i * 0.18;
				double sway = 0.22 * Math.sin(i * 0.7 + ph + t * 0.2) * (1 + i * 0.06);
				double rr = r * (1 + i * 0.03);
				double x = px + rx * rr + lx * sway, z = pz + rz * rr + lz * sway;
				if (i % 3 == 0) w.addParticle(FLAME_DEEP, x, py + y, z, 0, 0, 0);
				else w.addParticle(ParticleTypes.ENTITY_EFFECT, x, py + y, z, 1.0, 0.10, 0.05);
			}
		}

		// 4) ประกายไฟลอยขึ้น
		for (int k = 0; k < 3; k++) {
			double a = RNG.nextDouble() * Math.PI * 2, r = RNG.nextDouble() * 1.5;
			w.addParticle(ParticleTypes.CRIMSON_SPORE, px + Math.cos(a) * r, py + RNG.nextDouble() * 3.0, pz + Math.sin(a) * r, 0, 0.04, 0);
		}

		// 5) วงโคจรบางๆ เอียงรอบเอว (เหมือนเส้นวงรีสีขาวในรูป)
		if (t % 2 == 0) {
			for (int i = 0; i < 32; i++) {
				double ang = Math.PI * 2 * i / 32 + t * 0.1;
				double lx = 1.15 * Math.cos(ang), lz = 1.15 * Math.sin(ang);
				w.addParticle(RING, px + lx, py + 1.0 + lz * 0.35, pz + lz * 0.94, 0, 0, 0);
			}
		}
	}

	/** วาดวงเวทที่พื้นใต้เท้า + ดวงตาลอยเหนือหัว ให้ผู้เล่นทุกคนที่มีพลัง */
	public static void renderEyes(WorldRenderContext ctx) {
		if (ctx.world() == null || DemonAwakeningClient.ACTIVE.isEmpty() || ctx.consumers() == null) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		Camera cam = ctx.camera();
		Vec3d cp = cam.getPos();
		float td = ctx.tickDelta();

		for (UUID id : DemonAwakeningClient.ACTIVE) {
			PlayerEntity p = ctx.world().getPlayerByUuid(id);
			if (p == null) continue;
			float time = p.age + td;
			Vec3d feet = p.getLerpedPos(td);
			MatrixStack m = ctx.matrixStack();

			// ---- วงเวทที่พื้น ----
			float size = 1.9f * (1f + 0.04f * (float) Math.sin(time * 0.15));
			m.push();
			m.translate(feet.x - cp.x, feet.y + 0.03 - cp.y, feet.z - cp.z);
			m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 1.2f));
			VertexConsumer cvc = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(CIRCLE));
			MatrixStack.Entry ce = m.peek();
			Matrix4f cpm = ce.getPositionMatrix();
			Matrix3f cnm = ce.getNormalMatrix();
			vtx(cvc, cpm, cnm, -size, 0, -size, 0f, 0f);
			vtx(cvc, cpm, cnm, -size, 0,  size, 0f, 1f);
			vtx(cvc, cpm, cnm,  size, 0,  size, 1f, 1f);
			vtx(cvc, cpm, cnm,  size, 0, -size, 1f, 0f);
			m.pop();

			// ---- ดวงตาเหนือหัว ----
			if (p == mc.player && !cam.isThirdPerson()) continue;
			Vec3d pos = feet.add(0, p.getHeight() + 0.8 + 0.08 * Math.sin(time * 0.15), 0);
			float half = 0.45f * (1f + 0.08f * (float) Math.sin(time * 0.3));
			m.push();
			m.translate(pos.x - cp.x, pos.y - cp.y, pos.z - cp.z);
			m.multiply(cam.getRotation());
			VertexConsumer vc = ctx.consumers().getBuffer(RenderLayer.getEntityTranslucentEmissive(EYE_SMALL));
			MatrixStack.Entry e = m.peek();
			Matrix4f pm = e.getPositionMatrix();
			Matrix3f nm = e.getNormalMatrix();
			vtx(vc, pm, nm, -half, -half, 0f, 1f, 1f);
			vtx(vc, pm, nm, -half,  half, 0f, 1f, 0f);
			vtx(vc, pm, nm,  half,  half, 0f, 0f, 0f);
			vtx(vc, pm, nm,  half, -half, 0f, 0f, 1f);
			m.pop();
		}
	}

	private static void vtx(VertexConsumer vc, Matrix4f pm, Matrix3f nm, float x, float y, float z, float u, float v) {
		vc.vertex(pm, x, y, z).color(255, 255, 255, 255).texture(u, v)
			.overlay(OverlayTexture.DEFAULT_UV).light(0xF000F0).normal(nm, 0f, 1f, 0f).next();
	}
}
