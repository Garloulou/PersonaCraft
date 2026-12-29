package com.garlou.personacraft.persona;

import com.garlou.personacraft.contract.HudSnapshot;
import com.garlou.personacraft.contract.PersonaData;
import com.garlou.personacraft.contract.SkillData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Mutable server-side Persona runtime state for a single player.
 */
public final class PlayerPersonaState {
	private Persona activePersona;
	private int level;
	private int currentXp;
	private int nextLevelXp;
	private int hp;
	private int maxHp;
	private int sp;
	private int maxSp;
	private int selectedSkillIndex;
	private boolean summoned;
	private int oneMoreTicks;
	private final Map<String, Integer> skillCooldowns = new HashMap<>();
	private final Set<String> unlockedPersonas = new LinkedHashSet<>();
	private final Map<Arcana, Integer> confidantRanks = new EnumMap<>(Arcana.class);

	public PlayerPersonaState(Persona starter) {
		unlockedPersonas.add("arsene");
		unlockedPersonas.add("pixie");
		equip(starter);
	}

	public void equip(Persona persona) {
		this.activePersona = persona;
		this.unlockedPersonas.add(persona.id());
		this.level = persona.level();
		this.currentXp = 0;
		this.nextLevelXp = computeNextLevelXp(this.level);
		this.maxHp = persona.maxHp();
		this.maxSp = persona.maxSp();
		this.hp = this.maxHp;
		this.sp = this.maxSp;
		this.selectedSkillIndex = 0;
		this.oneMoreTicks = 0;
		this.skillCooldowns.clear();
	}

	private static int computeNextLevelXp(int level) {
		return 100 + (level - 1) * 50;
	}

	public Persona getActivePersona() {
		return activePersona;
	}

	public int getLevel() {
		return level;
	}

	public int getCurrentXp() {
		return currentXp;
	}

	public int getNextLevelXp() {
		return nextLevelXp;
	}

	public int getHp() {
		return hp;
	}

	public int getMaxHp() {
		return maxHp;
	}

	public int getSp() {
		return sp;
	}

	public int getMaxSp() {
		return maxSp;
	}

	public int getSelectedSkillIndex() {
		return selectedSkillIndex;
	}

	public boolean isSummoned() {
		return summoned;
	}

	public void setSummoned(boolean summoned) {
		this.summoned = summoned;
	}

	public int getOneMoreTicks() {
		return oneMoreTicks;
	}

	public Set<String> getUnlockedPersonas() {
		return Collections.unmodifiableSet(unlockedPersonas);
	}

	public int getConfidantRank(Arcana arcana) {
		return confidantRanks.getOrDefault(arcana, 1);
	}

	public int rankUpConfidant(Arcana arcana) {
		int current = getConfidantRank(arcana);
		if (current >= 10) {
			return 10;
		}
		int next = current + 1;
		confidantRanks.put(arcana, next);
		return next;
	}

	public int applyArcanaBurst(Arcana arcana) {
		int bonusXp = getConfidantRank(arcana) * 35;
		return addXp(bonusXp);
	}

	public void triggerOneMore(int ticks) {
		this.oneMoreTicks = Math.max(this.oneMoreTicks, ticks);
	}

	public void consumeOneMore() {
		this.oneMoreTicks = 0;
	}

	public void selectSkill(int index) {
		int size = activePersona.skills().size();
		if (size <= 0) {
			this.selectedSkillIndex = 0;
			return;
		}
		this.selectedSkillIndex = Math.floorMod(index, size);
	}

	public Skill getSelectedSkill() {
		List<Skill> skills = activePersona.skills();
		if (skills.isEmpty()) {
			return null;
		}
		int idx = Math.floorMod(selectedSkillIndex, skills.size());
		return skills.get(idx);
	}

	public int getCooldown(String skillId) {
		return skillCooldowns.getOrDefault(skillId, 0);
	}

	public void setCooldown(String skillId, int ticks) {
		if (ticks <= 0) {
			skillCooldowns.remove(skillId);
		} else {
			skillCooldowns.put(skillId, ticks);
		}
	}

	public boolean spendSp(int amount) {
		if (sp < amount) {
			return false;
		}
		sp -= amount;
		return true;
	}

	public void heal(int hpAmount, int spAmount) {
		this.hp = Math.min(maxHp, Math.max(0, this.hp + hpAmount));
		this.sp = Math.min(maxSp, Math.max(0, this.sp + spAmount));
	}

	public void restoreAll() {
		this.hp = maxHp;
		this.sp = maxSp;
		this.skillCooldowns.clear();
	}

	/**
	 * Adds XP and returns the number of levels gained.
	 */
	public int addXp(int amount) {
		if (amount <= 0) {
			return 0;
		}
		int levelsGained = 0;
		currentXp += amount;
		while (currentXp >= nextLevelXp) {
			currentXp -= nextLevelXp;
			level++;
			levelsGained++;
			maxHp += 8;
			maxSp += 5;
			hp = maxHp;
			sp = maxSp;
			nextLevelXp = computeNextLevelXp(level);
		}
		return levelsGained;
	}

	/**
	 * Restores XP / level after loading from NBT.
	 * Sets the level directly (does NOT trigger level-up events).
	 */
	public void restoreProgress(int savedLevel, int savedXp) {
		if (savedLevel > this.level) {
			this.level = savedLevel;
			// Recalculate stats for the saved level
			int delta = savedLevel - activePersona.level();
			this.maxHp = activePersona.maxHp() + delta * 8;
			this.maxSp = activePersona.maxSp() + delta * 5;
		}
		this.currentXp = savedXp;
		this.nextLevelXp = computeNextLevelXp(this.level);
	}

	/**
	 * Restores HP / SP after loading from NBT (clamped to current max values).
	 */
	public void restoreVitals(int savedHp, int savedSp) {
		this.hp = Math.min(this.maxHp, Math.max(0, savedHp));
		this.sp = Math.min(this.maxSp, Math.max(0, savedSp));
	}

	/**
	 * Advances per-tick timers. Returns true if HUD-visible state changed.
	 */
	public boolean tick(long gameTime) {
		boolean changed = false;
		if (oneMoreTicks > 0) {
			oneMoreTicks--;
			changed = true;
		}
		if (!skillCooldowns.isEmpty()) {
			var it = skillCooldowns.entrySet().iterator();
			while (it.hasNext()) {
				var entry = it.next();
				int next = entry.getValue() - 1;
				if (next <= 0) {
					it.remove();
				} else {
					entry.setValue(next);
				}
			}
			changed = true;
		}
		if (gameTime % 40L == 0L && sp < maxSp) {
			sp = Math.min(maxSp, sp + 1);
			changed = true;
		}
		return changed;
	}

	public PersonaData toPersonaData() {
		List<SkillData> skillData = activePersona.skills().stream()
			.map(skill -> SkillRegistry.toData(skill, getCooldown(skill.id()), true))
			.toList();
		return new PersonaData(
			activePersona.id(),
			activePersona.name(),
			activePersona.arcana(),
			level,
			currentXp,
			nextLevelXp,
			skillData
		);
	}

	public HudSnapshot toHudSnapshot() {
		return new HudSnapshot(
			toPersonaData(),
			hp,
			maxHp,
			sp,
			maxSp,
			selectedSkillIndex,
			summoned,
			oneMoreTicks
		);
	}

	public CompoundTag saveToNbt() {
		CompoundTag tag = new CompoundTag();
		tag.putString("personaId", activePersona.id());
		tag.putInt("level", level);
		tag.putInt("currentXp", currentXp);
		tag.putInt("nextLevelXp", nextLevelXp);
		tag.putInt("hp", hp);
		tag.putInt("maxHp", maxHp);
		tag.putInt("sp", sp);
		tag.putInt("maxSp", maxSp);
		tag.putInt("selectedSkillIndex", selectedSkillIndex);
		tag.putBoolean("summoned", summoned);
		ListTag unlockedList = new ListTag();
		for (String id : unlockedPersonas) {
			unlockedList.add(StringTag.valueOf(id));
		}
		tag.put("unlockedPersonas", unlockedList);
		CompoundTag ranksTag = new CompoundTag();
		for (Map.Entry<Arcana, Integer> entry : confidantRanks.entrySet()) {
			ranksTag.putInt(entry.getKey().name(), entry.getValue());
		}
		tag.put("confidantRanks", ranksTag);
		return tag;
	}

	public static PlayerPersonaState loadFromNbt(CompoundTag tag) {
		String id = tag.getString("personaId");
		Persona persona = PersonaRegistry.get(id).orElse(PersonaRegistry.defaultPersona());
		PlayerPersonaState state = new PlayerPersonaState(persona);
		if (tag.contains("unlockedPersonas", Tag.TAG_LIST)) {
			ListTag list = tag.getList("unlockedPersonas", Tag.TAG_STRING);
			for (int i = 0; i < list.size(); i++) {
				state.unlockedPersonas.add(list.getString(i));
			}
		}
		if (tag.contains("confidantRanks", Tag.TAG_COMPOUND)) {
			CompoundTag ranksTag = tag.getCompound("confidantRanks");
			for (String key : ranksTag.getAllKeys()) {
				try {
					Arcana arcana = Arcana.valueOf(key);
					state.confidantRanks.put(arcana, Math.max(1, Math.min(10, ranksTag.getInt(key))));
				} catch (IllegalArgumentException ignored) {
				}
			}
		}
		if (tag.contains("level")) {
			state.level = Math.max(1, tag.getInt("level"));
			state.currentXp = Math.max(0, tag.getInt("currentXp"));
			state.nextLevelXp = Math.max(50, tag.getInt("nextLevelXp"));
			state.maxHp = Math.max(1, tag.getInt("maxHp"));
			state.maxSp = Math.max(1, tag.getInt("maxSp"));
			state.hp = Math.min(state.maxHp, Math.max(0, tag.getInt("hp")));
			state.sp = Math.min(state.maxSp, Math.max(0, tag.getInt("sp")));
			state.selectSkill(tag.getInt("selectedSkillIndex"));
			state.summoned = tag.getBoolean("summoned");
		}
		return state;
	}
}
