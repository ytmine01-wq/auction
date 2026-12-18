package io.github.ytmine01.auction.command;

import io.github.ytmine01.auction.AuctionPlugin;
import org.bukkit.ChatColor;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import java.util.*;

public final class AuctionCommand implements CommandExecutor,TabCompleter {
    private static final List<String> SORTS=List.of("newest","oldest","price_asc","price_desc");
    private final AuctionPlugin plugin;
    public AuctionCommand(AuctionPlugin plugin){this.plugin=plugin;}

    @Override public boolean onCommand(CommandSender sender,Command command,String label,String[] args) {
        if(args.length>0&&args[0].equalsIgnoreCase("reload")) {
            if(!sender.hasPermission("auction.admin")){sender.sendMessage(ChatColor.RED+"권한이 없습니다.");return true;}
            plugin.reloadPluginConfig();sender.sendMessage(ChatColor.GREEN+"설정을 다시 불러왔습니다.");return true;
        }
        if(!(sender instanceof Player player)){sender.sendMessage("플레이어만 사용할 수 있습니다.");return true;}
        if(!player.hasPermission("auction.use")){player.sendMessage(ChatColor.RED+"권한이 없습니다.");return true;}
        try {
            if(args.length>0&&args[0].equalsIgnoreCase("sell")) {
                if(args.length<2){player.sendMessage("§e사용법: /auction sell <가격>");return true;}
                long price=Long.parseLong(args[1]);long max=plugin.getConfig().getLong("auction.max-price",1_000_000_000L);
                if(price<1||price>max){player.sendMessage("§c가격 범위를 확인하세요.");return true;}
                ItemStack hand=player.getInventory().getItemInMainHand();
                if(hand.getType().isAir()||plugin.currencyService().isCurrency(player,hand)){player.sendMessage("§c손에 등록할 아이템을 들어주세요.");return true;}
                long id=plugin.auctionService().create(player,price,hand.clone());hand.setAmount(0);
                player.sendMessage("§a경매 등록 완료. 등록 번호: #"+id);return true;
            }
            if(args.length>0&&args[0].equalsIgnoreCase("own")){plugin.auctionMenu().open(player,0,true);return true;}
            if(args.length>0&&args[0].equalsIgnoreCase("claim")) {
                boolean claimed=plugin.auctionService().claim(player);
                player.sendMessage(claimed?"§a판매 대금을 수령했습니다.":"§7수령할 판매 대금이 없습니다.");return true;
            }
            if(args.length>0&&args[0].equalsIgnoreCase("search")) {
                if(args.length<2){player.sendMessage("§e사용법: /auction search <검색어> [newest|oldest|price_asc|price_desc]");return true;}
                boolean hasSort=args.length>=3&&SORTS.contains(args[args.length-1].toLowerCase(Locale.ROOT));
                String sort=hasSort?args[args.length-1].toLowerCase(Locale.ROOT):"newest";
                String query=String.join(" ",Arrays.copyOfRange(args,1,hasSort?args.length-1:args.length));
                plugin.auctionMenu().open(player,0,false,query,sort);return true;
            }
            plugin.auctionMenu().open(player,0,false);
        } catch(NumberFormatException e){player.sendMessage("§c가격은 숫자로 입력하세요.");}
        catch(Exception e){player.sendMessage("§c요청 처리 실패: "+e.getMessage());plugin.getLogger().severe("Auction command failed: "+e);}
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender,Command command,String alias,String[] args) {
        if(args.length==1)return List.of("sell","own","claim","search","reload").stream()
                .filter(s->s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if(args.length==3&&args[0].equalsIgnoreCase("search"))return SORTS;
        return List.of();
    }
}
