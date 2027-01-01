package poorcatgirl.util;

import poorcatgirl.Poorcatgirl;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.ScorePlayerTeam;

import java.awt.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

public class TeamUtil {
    private static final Minecraft mc = Minecraft.getMinecraft();

    /** 上一次排好序的世界 tick + 实体数量，用来判断缓存能不能复用。 */
    private static long entitySortStamp = Long.MIN_VALUE;
    private static List<Entity> entitySortCache;

    public static boolean isEntityLoaded(Entity entity) {
        if (entity == null) return false;
        return TeamUtil.mc.theWorld.loadedEntityList.contains(entity);
    }

    /**
     * 按到相机的距离排序（远到近），远先画、近后画，近的盖住远的。
     * <p>
     * 原来的写法在排序比较器里现算距离、还拼 {@code UUID.toString()} 做次级比较：
     * 一次排序比较 O(n log n) 次、每次两次开方加一次字符串拼接，
     * 而这个方法每帧最多被 9 个模块（ESP / NameTags / Tracers / ItemESP /
     * Indicators / Radar …）各调一次，实体一多就是纯浪费。
     * <p>
     * 现在改成：
     * <ul>
     *   <li>先把每个实体的距离算一遍塞进 HashMap，比较器只读表；</li>
     *   <li>整份结果按「世界 tick + 实体数量」缓存——{@code posX/posY/posZ}
     *       只在每个 tick 更新，同一 tick 内排序结果完全一样，所以缓存不会
     *       改变任何行为，只是把 9 次排序压成 1 次。</li>
     * </ul>
     * 缓存有效期内返回同一个列表，调用方只读不写（现有调用点全是 stream 过滤
     * 或 for-each），别在上面 add/remove。
     */
    public static List<Entity> getLoadedEntitiesSorted() {
        if (TeamUtil.mc.theWorld == null) {
            return new ArrayList<Entity>();
        }
        final List<Entity> loaded = TeamUtil.mc.theWorld.loadedEntityList;
        // tick 只增不减，实体列表长度参与 key，保证中途增删会失效。
        final long stamp = TeamUtil.mc.theWorld.getTotalWorldTime() * 131L + loaded.size();
        if (stamp == entitySortStamp && entitySortCache != null) {
            return entitySortCache;
        }

        final int size = loaded.size();
        final HashMap<Entity, Double> dist = new HashMap<Entity, Double>(Math.max(16, size * 2));
        for (int i = 0; i < size; i++) {
            Entity e = loaded.get(i);
            dist.put(e, TeamUtil.mc.getRenderManager().getDistanceToCamera(e.posX, e.posY, e.posZ));
        }

        ArrayList<Entity> sorted = new ArrayList<Entity>(loaded);
        Collections.sort(sorted, new Comparator<Entity>() {
            @Override
            public int compare(Entity a, Entity b) {
                double dist1 = dist.get(a);
                double dist2 = dist.get(b);
                if (dist1 < dist2) {
                    return 1;
                }
                if (dist1 > dist2) {
                    return -1;
                }
                return a.getUniqueID().toString().compareTo(b.getUniqueID().toString());
            }
        });

        entitySortStamp = stamp;
        entitySortCache = sorted;
        return sorted;
    }

    public static float getHealthScore(EntityLivingBase entityLivingBase) {
        return entityLivingBase.getHealth() * (20.0f / (float) entityLivingBase.getTotalArmorValue());
    }

    public static String stripName(Entity entity) {
        return entity.getDisplayName().getFormattedText().replaceAll("§\\S$", "").replaceAll("(?i)§r", "§f").trim();
    }

    public static Color getTeamColor(EntityPlayer player, float alpha) {
        int colorCode = 0xFFFFFF;
        ScorePlayerTeam playerTeam = (ScorePlayerTeam) player.getTeam();
        if (playerTeam != null) {
            String colorPrefix = FontRenderer.getFormatFromString(playerTeam.getColorPrefix());
            if (colorPrefix.length() >= 2) {
                colorCode = TeamUtil.mc.fontRendererObj.getColorCode(colorPrefix.charAt(1));
            }
        }
        return new Color(colorCode & 0xFFFFFF | (int)(alpha * 255) << 24, true);
    }

    public static boolean isBot(EntityPlayer player) {
        if (player == TeamUtil.mc.thePlayer) {
            return false;
        }
        NetworkPlayerInfo playerInfo = mc.getNetHandler().getPlayerInfo(player.getName());
        if (playerInfo == null) {
            return true;
        }
        if (!ServerUtil.isHypixel()) return false;
        if (player.getName().startsWith("§k")) {
            return player.isInvisible();
        }
        if (playerInfo.getResponseTime() < 1) {
            return true;
        }
        ScorePlayerTeam playerTeam = playerInfo.getPlayerTeam();
        if (playerTeam == null) return false;
        if (!playerTeam.getTeamName().isEmpty()) return false;
        return playerTeam.getColorPrefix().equals("§c");
    }

    public static boolean isSameTeam(EntityPlayer player) {
        if (player == TeamUtil.mc.thePlayer) {
            return true;
        }
        NetworkPlayerInfo selfInfo = mc.getNetHandler().getPlayerInfo(TeamUtil.mc.thePlayer.getUniqueID());
        if (selfInfo == null) {
            return false;
        }
        ScorePlayerTeam selfTeam = selfInfo.getPlayerTeam();
        if (selfTeam == null) {
            return false;
        }
        NetworkPlayerInfo targetInfo = mc.getNetHandler().getPlayerInfo(player.getUniqueID());
        if (targetInfo == null) {
            return false;
        }
        ScorePlayerTeam targetTeam = targetInfo.getPlayerTeam();
        if (targetTeam == null) {
            return false;
        }
        return selfTeam.getColorPrefix().equals(targetTeam.getColorPrefix());
    }

    public static boolean hasTeamColor(EntityLivingBase entity) {
        if (entity == TeamUtil.mc.thePlayer) {
            return true;
        }
        NetworkPlayerInfo selfInfo = mc.getNetHandler().getPlayerInfo(TeamUtil.mc.thePlayer.getUniqueID());
        if (selfInfo == null) {
            return false;
        }
        ScorePlayerTeam selfTeam = selfInfo.getPlayerTeam();
        if (selfTeam == null) {
            return false;
        }
        if (selfTeam.getColorPrefix().length() < 2) {
            return false;
        }
        EntityLivingBase nearestArmorStand = TeamUtil.mc.theWorld.findNearestEntityWithinAABB(EntityArmorStand.class, entity.getEntityBoundingBox(), entity);
        if (nearestArmorStand != null) {
            return nearestArmorStand.getName().contains(selfTeam.getColorPrefix().substring(0, 2));
        }
        return false;
    }

    public static boolean isShop(EntityLivingBase entity) {
        if (entity == TeamUtil.mc.thePlayer) {
            return false;
        }
        EntityLivingBase armorStand = TeamUtil.mc.theWorld.findNearestEntityWithinAABB(EntityArmorStand.class, entity.getEntityBoundingBox(), entity);
        if (armorStand == null) return false;
        String displayName = armorStand.getName();
        if (displayName.contains("RIGHT CLICK")) return true;
        if (displayName.contains("ITEM SHOP")) return true;
        if (displayName.contains("UPGRADES")) return true;
        if (displayName.contains("BANKER")) return true;
        return displayName.contains("STREAK POWERS");
    }

    public static boolean isFriend(EntityPlayer player) {
        return Poorcatgirl.friendManager.isFriend(player.getName());
    }

    public static boolean isTarget(EntityPlayer player) {
        return Poorcatgirl.targetManager.isFriend(player.getName());
    }
}
