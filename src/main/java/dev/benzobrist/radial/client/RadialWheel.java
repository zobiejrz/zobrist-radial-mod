package dev.benzobrist.radial.client;

import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

/**
 * The wheel shown while the menu key is held: a ring around the crosshair with one slice per menu, clockwise from
 * 12 o'clock. It isn't a screen, so you can keep moving, and the mouse moves a cursor on it instead of the camera
 * ({@code MouseHandlerMixin}).
 */
public final class RadialWheel {
	private static final int INNER_RADIUS = 16;
	private static final double GAP = 1.0;
	private static final int BASE_COLOR = 0xA0181818;
	private static final int HOVER_COLOR = 0xC0707070;
	private static final int CURSOR_COLOR = 0xFFFFFFFF;
	private static final int TEXT_COLOR = 0xFFFFFFFF;

	private static boolean open;
	private static double cursorX;
	private static double cursorY;

	private RadialWheel() {
	}

	public static boolean isOpen() {
		return open;
	}

	/** Opens with the cursor on the crosshair. */
	static void open() {
		open = true;
		cursorX = 0.0;
		cursorY = 0.0;
	}

	static void close() {
		open = false;
	}

	/** The menu under the cursor, or null in the middle. */
	public static RadialMenus.@Nullable Menu hovered() {
		List<RadialMenus.Menu> menus = RadialMenus.all();
		int slice = getSliceAt(cursorX, cursorY, menus.size());
		return slice < 0 ? null : menus.get(slice);
	}

	/** Wider for more slices, so the icons fit round it. */
	private static int outerRadius(int slices) {
		if (slices > 8) {
			// Past 14 slices it keeps growing, so each icon still has its own width around the middle of the ring.
			return Math.max(68, slices * 6 - INNER_RADIUS);
		}
		return slices > 4 ? 54 : 46;
	}

	/** Mouse movement while open, in the units {@code LocalPlayer.turn} takes. Kept inside the ring. */
	public static void turn(double xo, double yo) {
		double scale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
		cursorX += xo / scale;
		cursorY += yo / scale;
		int outer = outerRadius(RadialMenus.all().size());
		double distance = Math.sqrt(cursorX * cursorX + cursorY * cursorY);
		if (distance > outer) {
			cursorX *= outer / distance;
			cursorY *= outer / distance;
		}
	}

	/** The slice under a point, or -1 in the middle. Slice 0 is at 12 o'clock, then clockwise. */
	private static int getSliceAt(double dx, double dy, int slices) {
		if (slices <= 0 || dx * dx + dy * dy < INNER_RADIUS * INNER_RADIUS) {
			return -1;
		}
		double angle = Math.toDegrees(Math.atan2(dx, -dy));
		return Math.floorMod((int) Math.round(angle / (360.0 / slices)), slices);
	}

	/** On the thin lines between slices. */
	private static boolean isGap(double dx, double dy, int slices) {
		if (slices < 2) {
			return false;
		}
		double width = 360.0 / slices;
		for (int i = 0; i < slices; i++) {
			double border = Math.toRadians(i * width + width / 2.0);
			double sin = Math.sin(border);
			double cos = -Math.cos(border);
			// Along the border's direction (sin, cos), and close to that line.
			if (dx * sin + dy * cos > 0.0 && Math.abs(dx * cos - dy * sin) < GAP) {
				return true;
			}
		}
		return false;
	}

	static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (!open) {
			return;
		}
		List<RadialMenus.Menu> menus = RadialMenus.all();
		int slices = menus.size();
		int outer = outerRadius(slices);
		int centerX = graphics.guiWidth() / 2;
		int centerY = graphics.guiHeight() / 2;
		extractRing(graphics, centerX, centerY, outer, slices, getSliceAt(cursorX, cursorY, slices));

		int iconRadius = (outer + INNER_RADIUS) / 2;
		for (int i = 0; i < slices; i++) {
			double angle = Math.toRadians(i * 360.0 / slices);
			int x = centerX + (int) Math.round(Math.sin(angle) * iconRadius);
			int y = centerY - (int) Math.round(Math.cos(angle) * iconRadius);
			graphics.fakeItem(menus.get(i).icon(), x - 8, y - 8);
		}
		int mouseX = centerX + (int) Math.round(cursorX);
		int mouseY = centerY + (int) Math.round(cursorY);
		graphics.fill(mouseX - 1, mouseY - 1, mouseX + 1, mouseY + 1, CURSOR_COLOR);

		RadialMenus.Menu hovered = hovered();
		if (hovered != null) {
			graphics.centeredText(Minecraft.getInstance().font, hovered.name(), centerX, centerY + outer + 4, TEXT_COLOR);
		}
	}

	/** The ring, one row at a time: each run of pixels in the same colour is one fill. */
	private static void extractRing(GuiGraphicsExtractor graphics, int centerX, int centerY, int outer, int slices, int hovered) {
		for (int y = -outer; y < outer; y++) {
			int runStart = 0;
			int runColor = 0;
			for (int x = -outer; x <= outer; x++) {
				int color = 0;
				if (x < outer) {
					double dx = x + 0.5;
					double dy = y + 0.5;
					double distanceSqr = dx * dx + dy * dy;
					if (distanceSqr <= outer * outer && distanceSqr >= INNER_RADIUS * INNER_RADIUS && !isGap(dx, dy, slices)) {
						color = getSliceAt(dx, dy, slices) == hovered ? HOVER_COLOR : BASE_COLOR;
					}
				}
				if (color != runColor) {
					if (runColor != 0) {
						graphics.fill(centerX + runStart, centerY + y, centerX + x, centerY + y + 1, runColor);
					}
					runStart = x;
					runColor = color;
				}
			}
		}
	}
}
