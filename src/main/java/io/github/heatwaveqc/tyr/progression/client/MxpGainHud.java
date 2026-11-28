package io.github.heatwaveqc.tyr.progression.client;

import io.github.heatwaveqc.tyr.progression.ProgressionMod;
import io.github.heatwaveqc.tyr.progression.network.MxpGainNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import java.lang.ref.WeakReference;
import java.math.BigDecimal;

/** Transient, server-driven MXP overlay. Does not replace vanilla XP. */
@EventBusSubscriber(modid=ProgressionMod.MOD_ID,value=Dist.CLIENT)
public final class MxpGainHud {
    private MxpGainHud(){}
    private static final int HOLD=60,FADE=20;
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(ProgressionMod.MOD_ID,"textures/gui/mxp_gain.png");
    private static WeakReference<LocalPlayer> owner=new WeakReference<>(null);
    private static int received=-1;
    private static long level;
    private static double fraction;
    private static BigDecimal earned=BigDecimal.ZERO;
    public static void accept(MxpGainNetwork.Gain gain){
        var p=Minecraft.getInstance().player;
        if(p==null||gain.level()<0||!Double.isFinite(gain.fraction())||gain.fraction()<0||gain.fraction()>1)return;
        try{
            BigDecimal delta=new BigDecimal(gain.amount());
            if(delta.signum()<=0||Math.abs((long)delta.scale())>128)return;
            boolean burst=p==owner.get()&&p.tickCount>=received&&p.tickCount-received<HOLD+FADE;
            earned=burst?earned.add(delta):delta;
            owner=new WeakReference<>(p);received=p.tickCount;level=gain.level();fraction=gain.fraction();
        }catch(NumberFormatException ignored){}
    }
    private static int alpha(int rgb,int a){return (a<<24)|(rgb&0xffffff);}
    @SubscribeEvent public static void render(RenderGuiEvent.Post event){
        var mc=Minecraft.getInstance();var p=mc.player;
        if(p==null||p!=owner.get()||!p.isAlive()||p.isSpectator()||p.isCreative()||mc.options.hideGui||mc.screen!=null||received<0)return;
        int age=p.tickCount-received;
        if(age<0||age>=HOLD+FADE)return;
        int a=age<HOLD?255:Math.max(0,255*(HOLD+FADE-age)/FADE);
        if(a<8)return;
        var g=event.getGuiGraphics();
        int width=Math.min(182,g.guiWidth()-20);if(width<100)return;
        int x=(g.guiWidth()-width)/2;
        // Allow extra vertical space for health rows/armor and avoid the vanilla XP/Botania area.
        int healthRows=Math.max(1,(int)Math.ceil((p.getMaxHealth()+p.getAbsorptionAmount())/20.0));
        int y=g.guiHeight()-64-Math.min(36,(healthRows-1)*5);
        if(p.getVehicle()!=null||p.isUnderWater())y-=12;
        if(y<18)return;
        int filled=(int)Math.round((width-2)*fraction);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f,1f,1f,a/255f);
        try{
            g.blit(TEXTURE,x,y,0f,0f,width,7,184,14);
            if(filled>0)g.blit(TEXTURE,x+1,y+1,1f,8f,filled,5,184,14);
        }finally{
            com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f,1f,1f,1f);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
        String gain=earned.round(new java.math.MathContext(5)).stripTrailingZeros().toPlainString();
        String title=mc.font.plainSubstrByWidth("MXP "+level+"  +"+gain,width);
        g.drawString(mc.font,title,x+(width-mc.font.width(title))/2,y-11,alpha(0xe6cbff,a),true);
    }
}
