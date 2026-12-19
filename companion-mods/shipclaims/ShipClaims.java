package net.autisnautics.shipclaims;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.*;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.*;
import dev.ryanhcode.sable.api.sublevel.*;
import dev.ryanhcode.sable.api.sublevel.ticket.SubLevelLoadingTicketType;
import dev.ryanhcode.sable.sublevel.*;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import xaero.pac.common.server.api.OpenPACServerAPI;
import xaero.pac.common.server.claims.protection.override.api.*;
import xaero.pac.common.server.player.config.api.v2.IPlayerConfigAPI;

@Mod("shipclaims")
public class ShipClaims implements IChunkAccessOverriderAPI {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks("shipclaims");
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems("shipclaims");
    static final DeferredBlock<Console> BLOCK = BLOCKS.register("console", Console::new);
    static final SubLevelLoadingTicketType<Boolean> TICKET = SubLevelLoadingTicketType.create(
        ResourceLocation.parse("shipclaims:physics"), com.mojang.serialization.Codec.BOOL);
    static final String[] MODES = {"Private","Allies","Public"};
    static ModConfigSpec.BooleanValue loading, physics;
    static final Map<ResourceLocation, Fleet> fleets = new HashMap<>();
    static OpenPACServerAPI api;

    public ShipClaims(IEventBus bus, ModContainer mod) {
        var b = new ModConfigSpec.Builder();
        loading = b.define("allow_plot_chunk_force_load", false);
        physics = b.define("allow_physics_force_load", false);
        mod.registerConfig(ModConfig.Type.SERVER,b.build());
        ITEMS.registerSimpleBlockItem(BLOCK);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        var events = NeoForge.EVENT_BUS;
        events.addListener((ServerStartedEvent e) -> {
            api = OpenPACServerAPI.get(e.getServer());
            api.getServerClaimsManager().getChunkAccessOverriderManager().register(this);
            for (var l : e.getServer().getAllLevels()) attach(l);
        });
        events.addListener((ServerTickEvent.Post e) -> {
            if (api == null) return;
            for (var l : e.getServer().getAllLevels()) {
                var f = attach(l);
                if (f != null && (f.pending || e.getServer().getTickCount()%20 == 0)) f.refresh();
            }
        });
        events.addListener((ServerStoppedEvent e) -> {fleets.clear(); api=null;});
        events.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            if(!(e.getLevel() instanceof ServerLevel l) || !(e.getEntity() instanceof ServerPlayer p)) return;
            var key=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getItemStack().getItem());
            if(!key.getNamespace().equals("create") || !(key.getPath().equals("wrench") || key.getPath().equals("super_glue"))) return;
            var f=fleets.get(l.dimension().location());
            Ship a=f==null?null:f.index.get(new ChunkPos(e.getPos()).toLong());
            if(a!=null && !a.allowed(p)) {
                e.setCancellationResult(InteractionResult.FAIL);
                e.setCanceled(true);
            }
        });
        events.addListener((BlockEvent.BreakEvent e) -> {
            if (e.getLevel() instanceof ServerLevel l && e.getState().is(BLOCK.get())) {
                Ship a = find(l,e.getPos());
                if (a != null && !a.admin(e.getPlayer())) e.setCanceled(true);
            }
        });
    }
    static Fleet attach(ServerLevel l) {
        var dim=l.dimension().location();
        var old=fleets.get(dim);
        if(old!=null && old.level==l) return old;
        var c=SubLevelContainer.getContainer(l);
        if(c==null) return null;
        var f=l.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Fleet::new,Fleet::new),"shipclaims");
        f.level=l;
        f.container=c;
        fleets.put(dim,f);
        c.addObserver(f);
        f.refresh();
        return f;
    }
    public String getName(){return "Ship Claims";}
    public ChunkAccessOverride overrideChunkAccess(ResourceLocation d,int x,int z,IPlayerConfigAPI cfg,
            Entity entity,UUID actor,MinecraftServer server,ChunkAccessOverride previous) {
        Fleet f=fleets.get(d);
        Ship a=f==null?null:f.index.get(ChunkPos.asLong(x,z));
        if(a==null || cfg==null || !a.owner.equals(cfg.getPlayerId())
                || previous.getType()!=ChunkAccessOverrideType.PASS) return previous;
        ServerPlayer p=entity instanceof ServerPlayer sp ? sp :
            (entity==null && actor!=null ? server.getPlayerList().getPlayer(actor) : null);
        if(p==null || p instanceof net.neoforged.neoforge.common.util.FakePlayer) return previous;
        return new ChunkAccessOverride(a.allowed(p)?ChunkAccessOverrideType.ALLOW:ChunkAccessOverrideType.PROTECT);
    }
    static ServerSubLevel ship(ServerLevel l,BlockPos pos) {
        var c=SubLevelContainer.getContainer(l);
        var chunk=new ChunkPos(pos);
        if(c==null || !c.inBounds(chunk)) return null;
        var plot=c.getPlot(chunk);
        return plot==null?null:(ServerSubLevel)plot.getSubLevel();
    }
    static Ship find(ServerLevel l,BlockPos pos) {
        var s=ship(l,pos);
        var f=fleets.get(l.dimension().location());
        var a=s==null||f==null?null:f.ships.get(s.getUniqueId());
        return a!=null && a.pos(s).equals(pos)?a:null;
    }
    static class Console extends Block {
        Console(){super(Properties.of().strength(4,1200).pushReaction(PushReaction.BLOCK));}
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            if(ctx.getLevel() instanceof ServerLevel l) {
                var s=ship(l,ctx.getClickedPos());
                if(s==null || api==null || !(ctx.getPlayer() instanceof ServerPlayer p)
                        || attach(l).ships.containsKey(s.getUniqueId())) {
                    if(ctx.getPlayer()!=null) ctx.getPlayer().displayClientMessage(Component.literal("Place one console per assembled ship."),true);
                    return null;
                }
            }
            return defaultBlockState();
        }
        public void setPlacedBy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.LivingEntity who,ItemStack stack) {
            if(level instanceof ServerLevel l && who instanceof ServerPlayer p && ship(l,pos) instanceof ServerSubLevel s) {
                var f=attach(l);
                f.ships.putIfAbsent(s.getUniqueId(),new Ship(p.getUUID(),pos.subtract(s.getPlot().getCenterBlock())));
                f.setDirty();
            }
        }
        protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
            if(level instanceof ServerLevel l && player instanceof ServerPlayer p) {
                var a=find(l,pos);
                if(a!=null && a.admin(p)) p.openMenu(new SimpleMenuProvider(
                    (id,inv,user)->new Panel(id,inv,l,pos.immutable(),a),Component.literal("Ship Claims")));
                else p.sendSystemMessage(Component.literal(a==null?"Replace this console on an assembled ship.":"Only the console owner can manage it."));
            }
            return InteractionResult.SUCCESS;
        }
        protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
            if(!next.is(this) && level instanceof ServerLevel l && find(l,pos)!=null)
                attach(l).remove(ship(l,pos),true);
            super.onRemove(state,level,pos,next,moving);
        }
    }

    static class Ship {
        UUID owner;
        BlockPos offset;
        int mode;
        boolean claimed,load,simulate;
        String lastError;
        Set<Long> chunks=new HashSet<>();
        Ship(UUID owner,BlockPos offset){this.owner=owner;this.offset=offset;}
        BlockPos pos(SubLevel s){return s.getPlot().getCenterBlock().offset(offset);}
        boolean admin(Player p){return owner.equals(p.getUUID()) || p.hasPermissions(2);}
        boolean allowed(Player p){
            if(admin(p)||mode==2) return true;
            if(mode==0) return false;
            var parties=api.getPartyManager();
            var own=parties.getPartyByMember(owner);
            var other=parties.getPartyByMember(p.getUUID());
            return own!=null && other!=null && (own.getId().equals(other.getId()) || own.isAlly(other.getId()));
        }
    }
    static class Fleet extends SavedData implements SubLevelObserver {
        ServerLevel level;
        ServerSubLevelContainer container;
        Map<UUID,Ship> ships=new HashMap<>();
        Map<Long,Ship> index=new HashMap<>();
        Fleet(){}
        Fleet(CompoundTag tag,HolderLookup.Provider provider){
            for(String key:tag.getAllKeys()){
                var t=tag.getCompound(key);
                var a=new Ship(t.getUUID("owner"),BlockPos.of(t.getLong("offset")));
                a.mode=t.getInt("mode");
                a.claimed=t.getBoolean("claimed");
                a.load=t.getBoolean("load");
                a.simulate=t.getBoolean("physics");
                for(long k:t.getLongArray("chunks")) a.chunks.add(k);
                ships.put(UUID.fromString(key),a);
            }
        }
        public CompoundTag save(CompoundTag tag,HolderLookup.Provider provider){
            ships.forEach((id,a)->{
                var t=new CompoundTag();
                t.putUUID("owner",a.owner);
                t.putLong("offset",a.offset.asLong());
                t.putInt("mode",a.mode);
                t.putBoolean("claimed",a.claimed);
                t.putBoolean("load",a.load);
                t.putBoolean("physics",a.simulate);
                t.putLongArray("chunks",a.chunks.stream().mapToLong(Long::longValue).toArray());
                tag.put(id.toString(),t);
            });
            return tag;
        }
        void release(Ship a,long key){
            var cm=api.getServerClaimsManager();
            var d=level.dimension().location();
            var c=new ChunkPos(key);
            var old=cm.get(d,c);
            if(old!=null && old.getPlayerId().equals(a.owner)) cm.unclaim(d,c.x,c.z);
            a.chunks.remove(key);
            index.remove(key,a);
            setDirty();
        }
        void clear(Ship a){
            for(long k:List.copyOf(a.chunks)) release(a,k);
        }
        void remove(ServerSubLevel s,boolean permanent){
            Ship a=ships.get(s.getUniqueId());
            if(a==null || api==null) return;
            clear(a);
            if(permanent){
                if(a.simulate) container.removeForceLoadTicket(s,TICKET,true);
                ships.remove(s.getUniqueId());
                setDirty();
            }
        }
        public void onSubLevelRemoved(SubLevel s,SubLevelRemovalReason reason){
            remove((ServerSubLevel)s,reason==SubLevelRemovalReason.REMOVED);
        }
        boolean pending;
        public void onSubLevelAdded(SubLevel s){
            // Sable allocates before it populates the plot. Wait for the post-tick event.
            pending=true;
        }
        void refresh(){
            pending=false;
            for(var id:List.copyOf(ships.keySet())){
                Ship a=ships.get(id);
                var s=(ServerSubLevel)container.getSubLevel(id);
                if(s==null){clear(a);continue;}
                if(!level.getBlockState(a.pos(s)).is(BLOCK.get())){remove(s,true);continue;}
                if(a.claimed) {
                    String error=sync(s,a);
                    var player=level.getServer().getPlayerList().getPlayer(a.owner);
                    if(player!=null && error!=null && !error.equals(a.lastError))
                        player.sendSystemMessage(Component.literal("Ship Claims • Check coverage on "+id+" • "+error));
                    a.lastError=player==null?null:error;
                }
            }
        }
        String sync(ServerSubLevel s,Ship a){
            var cm=api.getServerClaimsManager();
            var d=level.dimension().location();
            var origin=new ChunkPos(a.pos(s));
            Set<Long> wanted=new HashSet<>();
            wanted.add(origin.toLong());
            for(var h:s.getPlot().getLoadedChunks()){
                var c=h.getChunk().getPos();
                if(s.getPlot().contains(c)) wanted.add(c.toLong());
            }
            for(long k:List.copyOf(a.chunks)){
                if(!wanted.contains(k)){release(a,k);continue;}
                var old=cm.get(d,new ChunkPos(k));
                if(old==null || !a.owner.equals(old.getPlayerId())){
                    index.remove(k,a);
                    a.chunks.remove(k);
                    setDirty();
                } else index.put(k,a);
            }
            String error=null;
            for(long k:wanted){
                if(a.chunks.contains(k)) continue;
                var c=new ChunkPos(k);
                if(cm.get(d,c)!=null){error="Existing OPAC claim at "+c;continue;}
                var result=cm.tryToClaim(d,a.owner,-1,d,origin.x,origin.z,c.x,c.z,false);
                var now=cm.get(d,c);
                if(now==null || !a.owner.equals(now.getPlayerId())){
                    error="OPAC declined "+c+" ("+result.getResultType()+")";continue;
                }
                a.chunks.add(k);
                index.put(k,a);
                setDirty();
            }
            boolean enable=a.load && loading.get() && error==null;
            if(!changeLoad(a,origin,enable)){
                changeLoad(a,origin,false);
                enable=false;
                error="OPAC rejected force loading. Check your quota.";
            }
            if(a.load!=enable){a.load=enable;setDirty();}
            boolean run=enable && physics.get() && a.simulate;
            if(run) {
                if(!container.collectForceLoadTickets().getOrDefault(s,Set.of()).stream().anyMatch(t->t.type()==TICKET))
                    container.addForceLoadTicket(s,TICKET,true);
            } else if(a.simulate) {
                container.removeForceLoadTicket(s,TICKET,true);
                a.simulate=false;
                setDirty();
            }
            return error;
        }
        boolean changeLoad(Ship a,ChunkPos origin,boolean enabled){
            var cm=api.getServerClaimsManager();
            var d=level.dimension().location();
            boolean ok=true;
            for(long k:a.chunks){
                var c=new ChunkPos(k);
                var old=cm.get(d,c);
                if(old==null || !old.getPlayerId().equals(a.owner)) return false;
                if(old.isForceloadable()==enabled) continue;
                cm.tryToForceload(d,a.owner,d,origin.x,origin.z,c.x,c.z,enabled,false);
                var now=cm.get(d,c);
                if(now==null || now.isForceloadable()!=enabled) ok=false;
            }
            return ok;
        }
    }

    // Vanilla menu transport. Every slot is a server-side button, including shift clicks.
    static class Panel extends ChestMenu {
        final ServerLevel level;
        final BlockPos pos;
        final Ship a;
        final List<UUID> allies=new ArrayList<>();
        int page;
        Panel(int id,Inventory inv,ServerLevel level,BlockPos pos,Ship a){
            super(MenuType.GENERIC_9x3,id,inv,new SimpleContainer(27),3);
            this.level=level;this.pos=pos;this.a=a;
            draw();
        }
        public boolean stillValid(Player p){
            return p.level()==level && find(level,pos)==a && a.admin(p) && p.canInteractWithBlock(pos,4);
        }
        void button(int n,Item item,String name){
            var stack=new ItemStack(item);
            stack.set(DataComponents.CUSTOM_NAME,Component.literal(name));
            getContainer().setItem(n,stack);
        }
        void draw(){
            getContainer().clearContent();
            button(0,Items.SHIELD,a.claimed?"Unclaim ship ("+a.chunks.size()+" chunks)":"Claim ship");
            button(2,Items.IRON_DOOR,"Access • "+MODES[a.mode]);
            button(4,Items.ENDER_PEARL,"Plot loading • "+(!loading.get()?"Disabled by server":a.load?"On":"Off"));
            button(6,Items.CLOCK,"Physics ticket • "+(!physics.get()?"Disabled by server":a.simulate?"On":"Off"));
            button(8,Items.SPYGLASS,"Check coverage");
            var own=api.getPartyManager().getPartyByMember(a.owner);
            allies.clear();
            if(own==null || !own.getOwner().getUUID().equals(a.owner)){
                button(13,Items.PAPER,"Only an OPAC party owner can manage alliances");
                return;
            }
            var options=api.getPartyManager().getAllStream().filter(t->!t.getId().equals(own.getId()))
                .sorted(Comparator.comparing(t->t.getId())).toList();
            page=Math.max(0,Math.min(page,(options.size()-1)/9));
            for(var other:options.stream().skip(page*9L).limit(9).toList()){
                boolean allied=own.isAlly(other.getId());
                button(9+allies.size(),allied?Items.LIME_DYE:Items.GRAY_DYE,
                    (allied?"Remove OPAC alliance • ":"Ally entire OPAC party • ")+other.getOwner().getUsername());
                allies.add(other.getId());
            }
            if(page>0) button(18,Items.ARROW,"Previous parties");
            button(22,Items.BOOK,"Alliance changes apply to your whole OPAC party");
            if(options.size()>(page+1)*9) button(26,Items.ARROW,"More parties");
        }
        public ItemStack quickMoveStack(Player p,int slot){return ItemStack.EMPTY;}
        public void clicked(int n,int mouse,ClickType type,Player p){
            if(type!=ClickType.PICKUP || mouse!=0 || !stillValid(p) || n<0 || n>=27 || getSlot(n).getItem().isEmpty()) return;
            var f=attach(level);
            var s=ship(level,pos);
            String message=null;
            boolean initial=false;
            if(n==0){
                if(a.claimed){
                    if(a.simulate) f.container.removeForceLoadTicket(s,TICKET,true);
                    f.clear(a);
                    a.load=a.simulate=a.claimed=false;
                } else {
                    a.claimed=true;
                    initial=true;
                }
            } else if(n==2) a.mode=(a.mode+1)%3;
            else if(n==4 && loading.get() && a.claimed) a.load=!a.load;
            else if(n==6 && physics.get() && a.load){
                if(a.simulate) f.container.removeForceLoadTicket(s,TICKET,true);
                a.simulate=!a.simulate;
            } else if(n==18) page--;
            else if(n==26) page++;
            else if(n>=9 && n<9+allies.size() && p.getUUID().equals(a.owner)){
                var party=api.getPartyManager().getPartyByOwner(a.owner);
                UUID id=allies.get(n-9);
                if(party!=null && api.getPartyManager().getPartyById(id)!=null){
                    if(party.isAlly(id)) party.removeAllyParty(id);
                    else party.addAllyParty(id);
                }
            } else if(n==4 || n==6) message="Check server settings. Claim first, then enable plot loading before physics.";
            if(a.claimed){
                String error=f.sync(s,a);
                if(error!=null){
                    message=error;
                    if(initial){f.clear(a);a.claimed=false;}
                }
            }
            if(n==8 && message==null) message=a.claimed?"Covered plot chunks: "+a.chunks.size():"Unclaimed";
            if(message!=null) p.sendSystemMessage(Component.literal(message));
            f.setDirty();
            draw();
            sendAllDataToRemote();
        }
    }
}
