package io.github.ytmine01.auction.currency;

import org.bukkit.Bukkit;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Applies a datapack item modifier through vanilla commands.
 * A temporary offhand slot is restored in finally. Calls must be on the main thread.
 * Modifiers must be deterministic and must not depend on random/entity/location context.
 */
public final class ItemModifierExecutor {
    private static final Pattern RESOURCE_LOCATION=Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    private static final String OBJECTIVE="auc_mod";
    private static final String HOLDER="#aucmod";

    public ItemStack apply(Player player,ItemStack input,String modifier) {
        if(!Bukkit.isPrimaryThread())throw new IllegalStateException("Item modifiers must run on the server thread.");
        String key=modifier==null?"":modifier.trim().toLowerCase(Locale.ROOT);
        if(!RESOURCE_LOCATION.matcher(key).matches())throw new IllegalArgumentException("Invalid item modifier resource location: "+modifier);

        ItemStack original=player.getInventory().getItemInOffHand().clone();
        try {
            player.getInventory().setItemInOffHand(input.clone());
            Scoreboard scoreboard=Bukkit.getScoreboardManager().getMainScoreboard();
            Objective objective=scoreboard.getObjective(OBJECTIVE);
            if(objective==null)objective=scoreboard.registerNewObjective(OBJECTIVE,"dummy","Auction modifier execution");
            objective.getScore(HOLDER).setScore(0);
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(),"execute store success score "+HOLDER+" "+OBJECTIVE
                    +" run item modify entity "+player.getName()+" weapon.offhand "+key);
            int success=objective.getScore(HOLDER).getScore();
            scoreboard.resetScores(HOLDER);
            if(success!=1)throw new IllegalStateException("Modifier '"+key+"' was not applied. Check that the datapack is loaded and the resource location exists.");
            ItemStack result=player.getInventory().getItemInOffHand();
            if(result==null||result.getType().isAir())throw new IllegalStateException("Item modifier produced an empty stack.");
            return result.clone();
        } finally {
            player.getInventory().setItemInOffHand(original);
        }
    }
}
