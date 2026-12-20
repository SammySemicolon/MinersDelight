package com.sammy.minersdelight.content.block.copper_pot;

import net.minecraft.*;

public final class CopperPotServingDisplay {
	static final long CYCLE_MILLIS = 2000L;

	private CopperPotServingDisplay() {
	}

	public static int getGlobalIndex() {
		return (int) (Util.getMillis() / CYCLE_MILLIS % 2L);
	}

	public static class CycleState {
		private int displayedIndex = getGlobalIndex();
		private boolean hovered;
		private boolean waitingForSync;

		public int getDisplayedIndex(boolean hovered) {
			int globalIndex = getGlobalIndex();
			if (hovered) {
				this.hovered = true;
				this.waitingForSync = false;
				return this.displayedIndex;
			}

			if (this.hovered) {
				this.hovered = false;
				this.waitingForSync = true;
			}
			if (this.waitingForSync) {
				if (globalIndex == this.displayedIndex) {
					this.waitingForSync = false;
				}
				return this.displayedIndex;
			}

			this.displayedIndex = globalIndex;
			return this.displayedIndex;
		}
	}
}