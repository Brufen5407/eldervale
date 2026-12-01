package net.mcreator.eldervale.client.ui.rpg;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.resources.ResourceLocation;

/**
 * Display data for the skills of every class (client only): names, mana cost, cooldown, description, icon.
 * Single source for the class selection screen (FancyClassScreen) and the RPG menu (Skills section).
 *
 * The texts describe what the gameplay code really does (checked against the procedures and gameplay classes):
 * damage is written as a multiple of the caster's ATT stat, durations in seconds, areas in blocks.
 * Costs and cooldowns match the MCreator procedures and SkillHud's table.
 * If a number changes in the gameplay code, change it here too.
 */
public final class ClassCatalog {

	private ClassCatalog() {
	}

	/** kind: "SKILL 1", "SKILL 2" or "PASSIVE". mana / cooldown (seconds) are 0 for passives. icon is a file in textures/screens, null for passives. */
	public record Skill(String kind, String name, int mana, int cooldown, String desc, String icon) {
		public boolean passive() {
			return "PASSIVE".equals(kind);
		}

		public ResourceLocation iconTexture() {
			return icon == null ? null : ResourceLocation.fromNamespaceAndPath("eldervale", "textures/screens/" + icon);
		}
	}

	public record Info(String id, String name, Skill[] skills) {
	}

	private static final Map<String, Info> BY_ID = new HashMap<>();

	private static void add(String id, Skill s1, Skill s2, Skill passive) {
		String name = id.substring(0, 1).toUpperCase(Locale.ROOT) + id.substring(1);
		BY_ID.put(id, new Info(id, name, new Skill[]{s1, s2, passive}));
	}

	private static Skill sk1(String name, int mana, int cd, String desc, String icon) {
		return new Skill("SKILL 1", name, mana, cd, desc, icon);
	}

	private static Skill sk2(String name, int mana, int cd, String desc, String icon) {
		return new Skill("SKILL 2", name, mana, cd, desc, icon);
	}

	private static Skill pas(String name, String desc) {
		return new Skill("PASSIVE", name, 0, 0, desc, null);
	}

	static {
		add("paladin",
				sk1("Holy Shields", 50, 30, "For 5 seconds every hit the Paladin receives is blocked: no damage and no knockback.", "paladin_skill1.png"),
				sk2("Holy Zone", 30, 20, "The Paladin and every player within 5 blocks gain Resistance II and Regeneration II for 5 seconds.", "paladin_skill2.png"),
				pas("Sacred Zone", "Hostile monsters within 6 blocks of the Paladin are constantly slowed (Slowness II)."));
		add("berserker",
				sk1("Berserk Slam", 30, 12, "A leap upward; after 1 second the Berserker slams down and hits every hostile within 3.5 blocks for 2x ATT.", "berserker_skill1.png"),
				sk2("Berserk Charge", 20, 14, "A dash forward. Hostiles within 5 blocks of the start are knocked back; those within 3.5 blocks take 0.8x ATT.", "berserker_skill2.png"),
				pas("Berserk Mode", "Below 50% health: +50% attack damage and +50% speed, and a monster next to the target takes 50% of each hit. Damage taken +30%."));
		add("ranger",
				sk1("Decoy", 35, 25, "Invisibility and Speed II for 5s. A dummy appears: monsters within 6 blocks target it, and it vanishes after 8s.", "ranger_skill1.png"),
				sk2("Magic Arrows", 40, 12, "A leap backward, then 3 magic arrows (2.5x ATT each, with knockback) at the nearest visible monsters within 7.5 blocks.", "ranger_skill2.png"),
				pas("Crazy Reflex", "When the Ranger takes damage he gains Speed I for 3 seconds. It can trigger once every 8 seconds."));
		add("mage",
				sk1("Arcane Nova", 40, 12, "An arcane explosion around the Mage: every monster within 5 blocks takes 6x ATT and is thrown back.", "mageskill1.png"),
				sk2("Meteor Strike", 65, 20, "A meteor lands after 1s where the Mage looks (up to 12 blocks) and hits every monster within 4 blocks for 14x ATT.", "mageskill2.png"),
				pas("Arcane Mastery", "Each skill cast gives +10% damage to Mage skills for 4s, stacking up to 3 times (+30%). Casting again refreshes the timer."));
		add("assassin",
				sk1("Shadow Strike", 25, 8, "Teleports behind the nearest monster within 8 blocks and strikes for 2x ATT (3x if it is not looking at him). Invisible for 4s.", "assassin_skill1.png"),
				sk2("Smoke Bomb", 30, 18, "Invisibility for 5s and Speed II for 2s. Monsters within 4 blocks are slowed (Slowness IV) and lose him as target for 5s.", "assassin_skill2.png"),
				pas("Deadly Ambush", "+25% damage against enemies that are not targeting the Assassin; such a hit also gives Speed I and invisibility for 2s (every 5s)."));
		add("monk",
				sk1("Thousand Fists", 25, 7, "Teleports in front of an enemy within 10 blocks and throws 5 rapid punches of 0.4x ATT each. A landed combo adds a Flow State point.", "monk_skill1.png"),
				sk2("Divine Prayer", 35, 20, "The Monk cannot move for 5s. Every 0.5s he heals 2 HP (20 in total) and pushes hostile monsters within 5 blocks away.", "monk_skill2.png"),
				pas("Flow State", "Each consecutive hit raises attack speed: 2nd +5%, 3rd +10%, 4th and beyond +15%. The combo resets after 3s without hitting."));
		add("werewolf",
				sk1("Beast Transformation", 30, 25, "For 8s the Werewolf takes his beast form: +30% attack speed, +20% movement speed and 1 HP regenerated per second.", "werewolfskill1.png"),
				sk2("Feral Pounce", 20, 10, "Leaps at the nearest monster within 8 blocks and lands with a 2x ATT area attack (radius 3.5) that slows enemies for 3s.", "werewolfskill2.png"),
				pas("Predator's Instinct", "Below 50% health the Werewolf gains +15% movement speed and +15% attack speed. It stacks with Beast Transformation."));
		add("alchemist",
				sk1("Volatile Brew", 35, 12, "Throws a potion that bursts into a toxic cloud (radius 4, 4s): enemies inside take 1.5x ATT per second and are slowed.", "alchemistskill1.png"),
				sk2("Reactive Compound", 30, 14, "A substance sticks to the first enemy hit and explodes after 3s: 8x ATT to enemies within 3 blocks. Lost if it misses.", "alchemistskill2.png"),
				pas("Contamination", "Each potion that hits an enemy adds a stack. The 3rd stack bursts for 5x ATT extra damage. Stacks expire after 10s."));
		add("spellblade",
				sk1("Arcane Slash", 25, 8, "A magic wave 8 blocks long and 3 wide: every monster in its path takes 2x ATT damage.", "spellbladeskill1.png"),
				sk2("Phantom Edge", 40, 16, "A magic blade hits the nearest monster within 8 blocks for 3.5x ATT and slows it for 3s. With no target the cast is refunded.", "spellbladeskill2.png"),
				pas("Arcane Conversion", "Each melee hit that lands restores 2 mana, at most once every 2s. Skill hits do not count."));
	}

	/** classId is the value of PLAYER_CLASS (lower case); null when no class is chosen. */
	public static Info get(String classId) {
		return classId == null ? null : BY_ID.get(classId.toLowerCase(Locale.ROOT));
	}
}
