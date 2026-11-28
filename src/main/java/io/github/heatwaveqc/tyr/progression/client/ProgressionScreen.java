package io.github.heatwaveqc.tyr.progression.client;

import com.google.gson.*;
import io.github.heatwaveqc.tyr.progression.foundation.SkillGraph;
import io.github.heatwaveqc.tyr.progression.network.ProgressionMenuNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

/** Epiphany-inspired connected module/tree browser, backed solely by server snapshots.
 * Uses the attributed Epiphany-derived TreeLayout. No upstream LDLib2 UI or assets required.
 */
public final class ProgressionScreen extends Screen {
    private static final int NODE_W=88,NODE_H=34,GAP_X=8,GAP_Y=9;
    private String pathId,selection="";
    private JsonObject data;
    private List<String> paths=List.of();
    private final Map<String,JsonObject> nodes=new LinkedHashMap<>();
    private SkillGraph.Graph graph;
    private int layoutColumns;
    private static boolean reward(JsonObject n){return n.has("auto")&&n.get("auto").getAsBoolean();}
    private static boolean toggle(JsonObject n){return n.has("activation_mode")&&n.get("activation_mode").getAsString().equals("toggle")&&n.get("owned").getAsInt()>0;}
    private static boolean mastered(JsonObject n){return n.get("owned").getAsInt()>=n.get("maximum").getAsInt();}
    private int columns(){return Math.max(1,Math.min(16,(viewportRight()-viewportLeft()-16+GAP_X)/(NODE_W+GAP_X)));}
    private void relayout(){
        layoutColumns=columns();
        var specs=new ArrayList<SkillGraph.Skill>();
        var lanes=new LinkedHashMap<String,Integer>();
        for(var row:nodes.values()){
            String id=row.get("id").getAsString();
            String lane=row.has("lane")?row.get("lane").getAsString():"";
            int order=lanes.computeIfAbsent(lane,k->lanes.size());
            specs.add(new SkillGraph.Skill(id,order,strings(row,"requires").stream().filter(nodes::containsKey).toList(),strings(row,"requires_any").stream().filter(nodes::containsKey).toList()));
        }
        graph=SkillGraph.arrangeGrouped(specs,layoutColumns,NODE_W,NODE_H,GAP_X,GAP_Y);
    }
    private final Map<String,int[]> panByPath=new HashMap<>();
    private int panX,panY,ticks;
    private Button purchase,respec,activate,currencyButton,bindKey;
    private String capturePath="",captureSkill="",bindingNotice="";
    private String currencyChoice="";
    private boolean confirmRespec;
    public ProgressionScreen(String pathId){super(Component.literal("Progression"));this.pathId=pathId;}
    private void request(){PacketDistributor.sendToServer(new ProgressionMenuNetwork.Request(pathId));}
    private static List<String> strings(JsonObject row,String key){
        List<String> result=new ArrayList<>();
        if(row.has(key))for(var entry:row.getAsJsonArray(key))result.add(entry.getAsString());
        return result;
    }
    private static List<JsonObject> purchaseSources(JsonObject node){
        if(node==null||!node.has("purchase_sources"))return List.of();
        var result=new ArrayList<JsonObject>();
        for(var row:node.getAsJsonArray("purchase_sources"))result.add(row.getAsJsonObject());
        return result;
    }
    private JsonObject selectedSource(JsonObject node){
        var sources=purchaseSources(node);
        if(sources.isEmpty())return null;
        return sources.stream().filter(row->row.get("system").getAsString().equals(currencyChoice))
                .findFirst().orElse(sources.getFirst());
    }
    private String selectedCurrency(JsonObject node){
        var selected=selectedSource(node);
        return selected==null?"":selected.get("system").getAsString();
    }
    private boolean selectedBuyable(JsonObject node){
        var selected=selectedSource(node);
        return selected!=null && selected.get("buyable").getAsBoolean();
    }
    private void cycleCurrency(){
        var sources=purchaseSources(nodes.get(selection));
        if(sources.size()<2)return;
        int current=0;
        for(int i=0;i<sources.size();i++)
            if(sources.get(i).get("system").getAsString().equals(currencyChoice))current=i;
        currencyChoice=sources.get((current+1)%sources.size()).get("system").getAsString();
    }
    private static String label(String id){
        String name=id.substring(id.lastIndexOf(':')+1).replace('_',' ');
        return name.isEmpty()?"":Character.toUpperCase(name.charAt(0))+name.substring(1);
    }
    private static String title(JsonObject row,String fallback){
        return row!=null&&row.has("title")&&!row.get("title").getAsString().isEmpty()?row.get("title").getAsString():label(fallback);
    }
    public static void receive(String json){
        if(!(Minecraft.getInstance().screen instanceof ProgressionScreen screen))return;
        try{
            JsonObject parsed=JsonParser.parseString(json).getAsJsonObject();
            String received=parsed.get("path").getAsString();
            if(!screen.pathId.isEmpty()&&!screen.pathId.equals(received)&&strings(parsed,"paths").contains(screen.pathId))return;
            screen.pathId=received;screen.paths=List.copyOf(strings(parsed,"paths"));
            var next=new LinkedHashMap<String,JsonObject>();
            for(var entry:parsed.getAsJsonArray("skills")){
                var row=entry.getAsJsonObject();String id=row.get("id").getAsString();
                next.put(id,row);
            }
            // Filter only alternatives made impossible by an already committed choice.
            var hidden=io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.hiddenChoices(next.values().stream().map(n->new io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.Choice(n.get("id").getAsString(),n.has("choice_group")?n.get("choice_group").getAsString():"",n.get("owned").getAsInt(),strings(n,"requires"),strings(n,"requires_any"))).toList());
            hidden.forEach(next::remove);
            screen.nodes.clear();screen.nodes.putAll(next);screen.relayout();screen.data=parsed;
            if(!next.containsKey(screen.selection)){screen.selection="";screen.currencyChoice="";}
            var current=screen.nodes.get(screen.selection);
            if(current!=null)screen.currencyChoice=screen.selectedCurrency(current);
            screen.clampPan();
        }catch(RuntimeException ignored){/* malformed or incomplete network update does not replace the last valid view */}
    }
    @Override protected void init(){
        int x=10,y=28;
        addRenderableWidget(Button.builder(Component.literal("<"),b->cycle(-1)).bounds(x,y,24,20).build());
        addRenderableWidget(Button.builder(Component.literal(">"),b->cycle(1)).bounds(x+29,y,24,20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(Math.max(10,width-66),height-25,56,20).build());
        purchase=addRenderableWidget(Button.builder(Component.literal("Learn rank"),b->{
            JsonObject n=nodes.get(selection);
            if(n!=null&&selectedBuyable(n)){
                if(n.has("external_reward") && n.get("external_reward").getAsBoolean())
                    PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"external_buy",selection,selectedCurrency(n)));
                else PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"buy",selection,selectedCurrency(n)));
            }
        }).bounds(10,height-25,90,20).build());
        respec=addRenderableWidget(Button.builder(Component.literal("Respec"),b->{
            if(data==null||!data.get("joined").getAsBoolean())return;
            if(!confirmRespec){confirmRespec=true;respec.setMessage(Component.literal("Confirm reset"));}
            else{confirmRespec=false;respec.setMessage(Component.literal("Respec"));
                PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"respec","",""));}
        }).bounds(105,height-25,94,20).build());
        activate=addRenderableWidget(Button.builder(Component.literal("Activate"),b->{
            var node=nodes.get(selection);
            if(node!=null&&node.has("activation_ready")&&node.get("activation_ready").getAsBoolean())
                PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"activate",selection,""));
        }).bounds(204,height-25,80,20).build());
        currencyButton=addRenderableWidget(Button.builder(Component.literal("Currency"),b->
            cycleCurrency()).bounds(289,height-25,126,20).build());
        bindKey=addRenderableWidget(Button.builder(Component.literal("Bind key"),b->{
            if(!captureSkill.isEmpty()){capturePath="";captureSkill="";bindingNotice="";return;}
            var node=nodes.get(selection);
            if(node!=null&&node.has("activation_mode")){
                if(NativeSkillKeys.has(pathId,selection)){
                    bindingNotice="Configure this key in Options > Controls";return;
                }
                capturePath=pathId;captureSkill=selection;bindingNotice="";
            }
        }).bounds(Math.max(12,width-150),6,138,20).build());
        if(data!=null&&layoutColumns!=columns())relayout();
        clampPan();request();
    }
    @Override public void tick(){if(++ticks%40==0)request();}
    private void cycle(int delta){
        if(paths.isEmpty())return;
        String next=paths.get(Math.floorMod(paths.indexOf(pathId)+delta,paths.size()));
        if(next.equals(pathId))return;
        panByPath.put(pathId,new int[]{panX,panY});pathId=next;
        var pos=panByPath.getOrDefault(next,new int[2]);panX=pos[0];panY=pos[1];
        data=null;graph=null;nodes.clear();selection="";currencyChoice="";confirmRespec=false;
        capturePath="";captureSkill="";bindingNotice="";
        if(respec!=null)respec.setMessage(Component.literal("Respec"));request();
    }
    private int viewportLeft(){return 10;}
    private int viewportRight(){return width-10;}
    private int viewportTop(){return 76;}
    private int viewportBottom(){return height>=200?height-65:height-32;}
    private boolean inside(double x,double y){return x>=viewportLeft()&&x<viewportRight()&&y>=viewportTop()&&y<viewportBottom();}
    private void clampPan(){
        if(graph==null)return;
        int vw=Math.max(1,viewportRight()-viewportLeft()),vh=Math.max(1,viewportBottom()-viewportTop());
        panX=Math.max(0,Math.min(panX,Math.max(0,graph.layout().width()+16-vw)));
        panY=Math.max(0,Math.min(panY,Math.max(0,graph.layout().height()+12-vh)));
    }
    private int originX(){return viewportLeft()+Math.max(8,(viewportRight()-viewportLeft()-graph.layout().width())/2)-panX;}
    private int originY(){return viewportTop()+6-panY;}
    private void line(GuiGraphics g,String text,int x,int y,int available,int color){
        if(available>0)g.drawString(font,font.plainSubstrByWidth(text,available),x,y,color,false);
    }
    private static int color(JsonObject n){
        return switch(io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.state(n.get("owned").getAsInt(),n.get("maximum").getAsInt(),n.get("buyable").getAsBoolean())){
            case MASTERED -> 0xFF51401F;
            case IN_PROGRESS -> 0xFF203C57;
            case AVAILABLE -> 0xFF234937;
            case LOCKED -> 0xFF292632;
        };
    }
    private static int accent(JsonObject n){
        return switch(io.github.heatwaveqc.tyr.progression.foundation.SkillPresentation.state(n.get("owned").getAsInt(),n.get("maximum").getAsInt(),n.get("buyable").getAsBoolean())){
            case MASTERED -> 0xFFF1CF71;
            case IN_PROGRESS -> 0xFF81B9EF;
            case AVAILABLE -> 0xFF78CA93;
            case LOCKED -> 0xFF827D90;
        };
    }
    /**
     * Our progression canvas supplies its own opaque backdrop in render().
     * Screen.render() calls renderBackground() before rendering widgets;
     * invoking the vanilla implementation here would draw the menu blur
     * OVER the already-painted skills when super.render() runs at the end.
     * Keep this no-op so super.render() still draws buttons and handles
     * narration without a second blur/darkening pass.
     */
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial){
        // Intentionally no blur, panorama or additional background draw.
    }
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        // Fully opaque: never show a blurred/dimmed world through the skills.
        g.fill(0,0,width,height,0xFF13101D);
        g.fill(4,4,width-4,height-4,0xFF1A1725);
        line(g,"PROGRESSION",12,12,width-24,0xFFE8DFC9);
        line(g,title(data,pathId)+(data==null?"":data.get("eligible").getAsBoolean()?"":"  [locked]"),69,34,width-80,0xFFD4C4F0);
        JsonObject chosen=nodes.get(selection);
        if(purchase!=null)purchase.active=selectedBuyable(chosen);
        if(currencyButton!=null){
            currencyButton.visible=chosen!=null&&purchaseSources(chosen).size()>1&&width>=450;
            if(currencyButton.visible)currencyButton.setMessage(
                Component.literal("Pay: "+label(selectedCurrency(chosen))));
        }
        if(respec!=null)respec.active=data!=null&&data.get("joined").getAsBoolean();
        if(activate!=null){
            activate.visible=chosen!=null&&chosen.has("activation_mode")&&width>=355;
            activate.active=activate.visible&&chosen.get("activation_ready").getAsBoolean();
            if(activate.visible)activate.setMessage(Component.literal(chosen.get("activation_active").getAsBoolean()?"Active / off":"Activate"));
        }
        if(bindKey!=null){
            bindKey.visible=chosen!=null&&chosen.has("activation_mode");
            bindKey.active=bindKey.visible;
            if(bindKey.visible)bindKey.setMessage(Component.literal(!captureSkill.isEmpty()?"Press key (Esc cancels)":
                "Key: "+SkillKeybindings.label(pathId,selection)));
        }
        if(!captureSkill.isEmpty())line(g,"Press a key; Delete clears, Esc cancels",12,65,width-24,0xFFF0D997);
        if(data!=null&&graph!=null&&viewportBottom()>viewportTop()){
            line(g,(data.get("joined").getAsBoolean()?"Enrolled":"Not enrolled")+"   |   "+label(data.get("xp_channel").getAsString())+
                " level "+data.get("rank").getAsInt()+"   |   "+data.get("points").getAsInt()+" points"+(data.has("debt")&&data.get("debt").getAsLong()>0?" | debt "+data.get("debt").getAsLong():""),12,53,width-24,0xFFDBC895);
            if(data.has("next_challenge")){
                JsonObject challenge=data.getAsJsonObject("next_challenge");
                line(g,"Next challenge: "+challenge.get("title").getAsString()+
                    " ("+challenge.get("progress").getAsInt()+"/"+challenge.get("goal").getAsInt()+")",
                    12,65,width-24,0xFFB8B3C6);
            } else line(g,"Drag to pan · scroll vertically · select a skill",12,65,width-24,0xFFB8B3C6);
            if(!captureSkill.isEmpty()||!bindingNotice.isEmpty()){
                g.fill(10,63,width-10,75,0xFF1A1725);
                line(g,!captureSkill.isEmpty()?(bindingNotice.isEmpty()?"Press key · Delete clears · Esc cancels":bindingNotice+" · Esc cancels"):bindingNotice,12,65,width-24,0xFFF0D997);
            }
            g.fill(viewportLeft(),viewportTop(),viewportRight(),viewportBottom(),0xFF100F19);
            clampPan();int ox=originX(),oy=originY();
            g.enableScissor(viewportLeft(),viewportTop(),viewportRight(),viewportBottom());
            for(var edge:graph.connections()){
                var parent=graph.layout().positions().get(edge.parent());var child=graph.layout().positions().get(edge.child());
                int ax=ox+parent.x()+NODE_W/2,ay=oy+parent.y()+NODE_H,bx=ox+child.x()+NODE_W/2,by=oy+child.y(),mid=(ay+by)/2;
                int c=edge.alternative()?0xFFAF92D9:0xFF748896;
                g.fill(ax,ay,ax+1,mid+1,c);g.fill(Math.min(ax,bx),mid,Math.max(ax,bx)+1,mid+1,c);g.fill(bx,mid,bx+1,by,c);
            }
            for(var row:nodes.entrySet()){
                var n=row.getValue();var pos=graph.layout().positions().get(row.getKey());
                int x=ox+pos.x(),y=oy+pos.y();
                int a=accent(n),border=row.getKey().equals(selection)?0xFFF4F0E7:a;
                g.fill(x,y,x+NODE_W,y+NODE_H,border);g.fill(x+1,y+1,x+NODE_W-1,y+NODE_H-1,color(n));
                String name=title(n,row.getKey());
                if(reward(n))name="◆ "+name;
                String first=font.plainSubstrByWidth(name,NODE_W-8);
                line(g,first,x+4,y+3,NODE_W-8,0xFFF2EDEA);
                if(first.length()<name.length())line(g,name.substring(first.length()).stripLeading(),x+4,y+12,NODE_W-8,0xFFF2EDEA);
                int rank=n.get("owned").getAsInt(),max=n.get("maximum").getAsInt();
                String status=reward(n)?(mastered(n)?"Earned":"Challenge"):rank+"/"+max;
                if(mastered(n)&&!reward(n))status+=" ✓";
                line(g,status,x+4,y+21,NODE_W-(toggle(n)?32:8),a);
                if(toggle(n)){
                    boolean on=n.get("activation_active").getAsBoolean(),ready=n.get("activation_ready").getAsBoolean();
                    int sx=x+NODE_W-24,sy=y+20;
                    g.fill(sx,sy,sx+20,sy+10,ready?(on?0xFF388755:0xFF55515E):0xFF383641);
                    int thumb=on?sx+11:sx+2;
                    g.fill(thumb,sy+2,thumb+7,sy+8,0xFFF2F0F5);
                }
                if(!reward(n)&&max>0){
                    g.fill(x+4,y+31,x+NODE_W-4,y+33,0xFF171720);
                    int progress=(int)((long)(NODE_W-8)*Math.min(rank,max)/max);
                    if(progress>0)g.fill(x+4,y+31,x+4+progress,y+33,a);
                }
            }
            if(nodes.isEmpty())line(g,"No configured skills in this tree.",viewportLeft()+10,viewportTop()+10,viewportRight()-viewportLeft()-20,0xFFB8B3C6);
            g.disableScissor();
            if(chosen!=null){
                int y=viewportBottom()+4;
                var source=selectedSource(chosen);
                int price=source==null?chosen.get("price").getAsInt():source.get("price").getAsInt();
                String detail=reward(chosen)?(mastered(chosen)?"Challenge earned":"Challenge reward"):mastered(chosen)?"Mastered":price+" point"+(price==1?"":"s")+" via "+label(selectedCurrency(chosen));
                if(!reward(chosen)&&!mastered(chosen)&&data.has("wallets"))for(var walletEntry:data.getAsJsonArray("wallets")){
                    var wallet=walletEntry.getAsJsonObject();
                    if(wallet.get("id").getAsString().equals(selectedCurrency(chosen))){detail+=" · "+wallet.get("points").getAsInt()+" available";break;}
                }
                if(!mastered(chosen)&&chosen.has("required_invested_ranks"))detail+=" | Path ranks "+chosen.get("invested_ranks").getAsLong()+"/"+chosen.get("required_invested_ranks").getAsInt();
                line(g,title(chosen,selection)+" | "+detail,12,y,width-24,0xFFF0D997);
                line(g,chosen.has("description")?chosen.get("description").getAsString():"",12,y+11,width-24,0xFFD0CCDD);
            }
            if(inside(mx,my)){
                for(var row:nodes.entrySet()){
                    var pos=graph.layout().positions().get(row.getKey());int x=ox+pos.x(),y=oy+pos.y();
                    if(mx>=x&&mx<x+NODE_W&&my>=y&&my<y+NODE_H){
                        var n=row.getValue();List<Component> tooltip=new ArrayList<>();
                        tooltip.add(Component.literal(title(n,row.getKey())));
                        if(n.has("activation_mode"))tooltip.add(Component.literal("Key: "+SkillKeybindings.label(pathId,row.getKey())+
                            (NativeSkillKeys.has(pathId,row.getKey())?" (Controls)":" (Progression)")));
                        if(n.has("lane")&&!n.get("lane").getAsString().isBlank())tooltip.add(Component.literal(n.get("lane").getAsString()));
                        if(n.has("description")&&!n.get("description").getAsString().isBlank()){
                            for(String wordLine:n.get("description").getAsString().split("\\n")){
                                String remaining=wordLine;
                                while(!remaining.isEmpty()&&tooltip.size()<18){
                                    String chunk=font.plainSubstrByWidth(remaining,220);
                                    if(chunk.isEmpty())break;
                                    tooltip.add(Component.literal(chunk));remaining=remaining.substring(chunk.length()).stripLeading();
                                }
                            }
                        }
                        if(!reward(n)&&!mastered(n))for(var source:purchaseSources(n))
                            tooltip.add(Component.literal(
                                label(source.get("system").getAsString())+": "+
                                source.get("owned").getAsInt()+"/"+source.get("max_ranks").getAsInt()+
                                " ranks, "+source.get("price").getAsInt()+" pts/rank"));
                        if(!mastered(n)&&!reward(n)&&n.has("external_reward"))tooltip.add(Component.literal("Requires native Astral mastery"));
                        else if(!mastered(n)&&!reward(n)&&n.get("required_rank").getAsInt()>1)tooltip.add(Component.literal("Level: "+n.get("level_system").getAsString()+" "+n.get("required_rank").getAsInt()));
                        if(n.has("required_invested_ranks"))tooltip.add(Component.literal("Path ranks invested: "+n.get("invested_ranks").getAsLong()+" / "+n.get("required_invested_ranks").getAsInt()));
                        if(!strings(n,"requires").isEmpty())tooltip.add(Component.literal("All: "+String.join(", ",strings(n,"requires").stream().map(ProgressionScreen::label).toList())));
                        if(!strings(n,"requires_any").isEmpty())tooltip.add(Component.literal("Any: "+String.join(", ",strings(n,"requires_any").stream().map(ProgressionScreen::label).toList())));
                        if(!strings(n,"milestones").isEmpty())tooltip.add(Component.literal("Milestones: "+String.join(", ",strings(n,"milestones").stream().map(ProgressionScreen::label).toList())));
                        if(!n.get("eligible").getAsBoolean())tooltip.add(Component.literal("Eligibility condition not met"));
                        g.renderComponentTooltip(font,tooltip,mx,my);break;
                    }
                }
            }
        }else line(g,"Requesting skill data from server...",12,65,width-24,0xFFBBB5CB);
        super.render(g,mx,my,partial);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers){
        if(!captureSkill.isEmpty()){
            if(key==org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE){
                capturePath="";captureSkill="";bindingNotice="Binding cancelled";return true;
            }
            if(SkillKeybindings.modifierKey(key))return true;
            boolean clear=key==org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE||key==org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE;
            String error=SkillKeybindings.bind(capturePath,captureSkill,clear?-1:key,modifiers);
            if(error!=null){bindingNotice=error;return true;}
            bindingNotice=clear?"Key cleared":"Bound: "+SkillKeybindings.label(capturePath,captureSkill);
            capturePath="";captureSkill="";return true;
        }
        return super.keyPressed(key,scan,modifiers);
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        if(!captureSkill.isEmpty()){
            // Do not accidentally change the selected skill while capturing a key.
            if(bindKey!=null&&bindKey.isMouseOver(mx,my)){capturePath="";captureSkill="";bindingNotice="Binding cancelled";}
            return true;
        }
        if(super.mouseClicked(mx,my,button))return true;
        if(button!=0||graph==null||!inside(mx,my))return false;
        int ox=originX(),oy=originY();
        for(var row:nodes.entrySet()){
            var pos=graph.layout().positions().get(row.getKey());int x=ox+pos.x(),y=oy+pos.y();
            if(mx>=x&&mx<x+NODE_W&&my>=y&&my<y+NODE_H){
                selection=row.getKey();currencyChoice=selectedCurrency(nodes.get(selection));bindingNotice="";
                var n=row.getValue();
                if(toggle(n)&&mx>=x+NODE_W-24&&my>=y+20&&my<y+30&&n.get("activation_ready").getAsBoolean())
                    PacketDistributor.sendToServer(new ProgressionMenuNetwork.Mutate(pathId,"activate",selection,""));
                break;
            }
        }
        return true;
    }
    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){
        if(button==0&&graph!=null&&inside(mx,my)){panX-=(int)dx;panY-=(int)dy;clampPan();return true;}
        return super.mouseDragged(mx,my,button,dx,dy);
    }
    @Override public boolean mouseScrolled(double mx,double my,double sx,double sy){
        if(graph!=null&&inside(mx,my)){panY-=(int)(sy*32);panX-=(int)(sx*32);clampPan();return true;}
        return super.mouseScrolled(mx,my,sx,sy);
    }
    @Override public boolean isPauseScreen(){return false;}
}
