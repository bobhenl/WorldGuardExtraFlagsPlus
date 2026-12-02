package dev.tins.worldguardextraflagsplus.flags.helpers;

import java.util.Locale;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;

import com.google.common.collect.Sets;
import com.sk89q.worldguard.protection.flags.Flag;
import com.sk89q.worldguard.protection.flags.FlagContext;
import com.sk89q.worldguard.protection.flags.InvalidFlagFormat;
import com.sk89q.worldguard.protection.flags.SetFlag;

/**
 * Material set flag that also accepts Minecraft tags, e.g. {@code #shulker_boxes} or {@code #minecraft:logs}.
 * Tags are expanded into their materials when the flag is set, so the stored value stays a plain set of materials.
 */
public class MaterialTagSetFlag extends SetFlag<Material>
{
	private final boolean blocksOnly;

	public MaterialTagSetFlag(String name, Flag<Material> subFlag)
	{
		super(name, subFlag);
		this.blocksOnly = subFlag instanceof BlockMaterialFlag;
	}

	@Override
	public Set<Material> parseInput(FlagContext context) throws InvalidFlagFormat
	{
		String input = context.getUserInput().trim();
		Set<Material> items = Sets.newLinkedHashSet();
		if (input.isEmpty())
		{
			return items;
		}

		for (String str : input.split(","))
		{
			str = str.trim();
			if (str.isEmpty())
			{
				continue;
			}

			if (str.startsWith("#"))
			{
				items.addAll(this.expandTag(str.substring(1)));
			}
			else
			{
				items.add(this.getType().parseInput(context.copyWith(null, str, null)));
			}
		}
		return items;
	}

	private Set<Material> expandTag(String name) throws InvalidFlagFormat
	{
		NamespacedKey key = NamespacedKey.fromString(name.toLowerCase(Locale.ROOT));
		if (key == null)
		{
			throw new InvalidFlagFormat("Invalid tag name: #" + name);
		}

		String[] registries = this.blocksOnly
				? new String[] { Tag.REGISTRY_BLOCKS, Tag.REGISTRY_ITEMS }
				: new String[] { Tag.REGISTRY_ITEMS, Tag.REGISTRY_BLOCKS };

		boolean found = false;
		Set<Material> materials = Sets.newLinkedHashSet();
		for (String registry : registries)
		{
			Tag<Material> tag = Bukkit.getTag(registry, key, Material.class);
			if (tag == null)
			{
				continue;
			}

			found = true;
			for (Material material : tag.getValues())
			{
				if (material.isLegacy() || material.isAir() || (this.blocksOnly && !material.isBlock()))
				{
					continue;
				}
				materials.add(material);
			}

			if (!materials.isEmpty())
			{
				break;
			}
		}

		if (!found)
		{
			throw new InvalidFlagFormat("Unknown tag: #" + key + " (not a block or item tag)");
		}
		if (materials.isEmpty())
		{
			throw new InvalidFlagFormat("Tag #" + key + " has no " + (this.blocksOnly ? "block " : "") + "materials");
		}
		return materials;
	}
}
