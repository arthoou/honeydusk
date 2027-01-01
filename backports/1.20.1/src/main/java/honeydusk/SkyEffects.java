package honeydusk;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class SkyEffects {
    private static final int PERIOD = 64;
    private static final boolean[][] CELLS = new boolean[PERIOD][PERIOD];
    static {
        for (int z = 0; z < PERIOD; z++) for (int x = 0; x < PERIOD; x++)
            CELLS[z][x] = noise(x, z) > 0.53;
    }
    private static double hash(int x, int z) {
        int n = Math.floorMod(x, 16) * 374761393 + Math.floorMod(z, 16) * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        return ((n ^ (n >>> 16)) & 65535) / 65535.0;
    }
    private static double noise(int x, int z) {
        int a = x / 4, b = z / 4;
        double u = (x % 4) / 4.0, v = (z % 4) / 4.0;
        u = u*u*(3-2*u); v = v*v*(3-2*v);
        return (hash(a,b)*(1-u)+hash(a+1,b)*u)*(1-v)
                +(hash(a,b+1)*(1-u)+hash(a+1,b+1)*u)*v;
    }
    private static boolean cell(int x, int z) {
        return CELLS[Math.floorMod(z, PERIOD)][Math.floorMod(x, PERIOD)];
    }
    private static void begin() {
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
    }
    private static void end() {
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, float z, float r, float g, float blue, float a) {
        b.vertex(m, x,y,z).color(r,g,blue,a).endVertex();
    }
    static void sun(RenderLevelStageEvent e) {
        var level = Minecraft.getInstance().level;
        float angle = level.getSunAngle(e.getPartialTick());
        float sin = (float)Math.sin(angle), cos = (float)Math.cos(angle);
        if (cos < -0.15f) return;
        Vector3f dir = new Vector3f(-sin, cos, 0);
        Vector3f right = new Vector3f(0, 0, 1);
        Vector3f up = new Vector3f(dir).cross(right).normalize();
        Matrix4f m = e.getPoseStack().last().pose();
        begin();
        RenderSystem.disableDepthTest();
        try {
            var b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
            for (int i = 0; i < 48; i++) {
                float a = (float)(i * Math.PI / 24), c = (float)((i+1) * Math.PI / 24);
                haloVertex(b,m,dir,right,up,0,0,0.22f);
                haloVertex(b,m,dir,right,up,a,20,0);
                haloVertex(b,m,dir,right,up,c,20,0);
            }
            BufferUploader.drawWithShader(b.end());
        } finally { RenderSystem.enableDepthTest(); end(); }
    }
    private static void haloVertex(BufferBuilder b, Matrix4f m, Vector3f d, Vector3f r, Vector3f u, float a, float radius, float alpha) {
        float x = (float)Math.cos(a)*radius, y = (float)Math.sin(a)*radius;
        vertex(b,m,d.x*80+r.x*x+u.x*y,d.y*80+r.y*x+u.y*y,d.z*80+r.z*x+u.z*y,1,0.82f,0.53f,alpha);
    }
    static void clouds(RenderLevelStageEvent e) {
        cloudLayer(e, 220, 1.0, 0);
        if (Settings.preset == 3) cloudLayer(e, 250, 1.5, 23);
    }
    private static void cloudLayer(RenderLevelStageEvent e, float altitude, double scale, int shift) {
        var level = Minecraft.getInstance().level;
        var cam = e.getCamera().getPosition();
        double drift = (level.getGameTime() % 25600L + e.getPartialTick()) * 0.03;
        double wx = (cam.x + drift * (shift == 0 ? 1 : 1.4)) / scale + shift * 12, wz = cam.z / scale;
        int cx = (int)Math.floor(wx/12), cz = (int)Math.floor(wz/12);
        float ox = (float)((cx*12-wx)*scale), oz = (float)((cz*12-wz)*scale);
        float cellSize = (float)(12 * scale);
        float y = (float)(altitude-cam.y);
        if (Math.abs(y) > 160) return;
        Matrix4f m = e.getPoseStack().last().pose();
        begin();
        RenderSystem.enableDepthTest();
        try {
            var b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int z=-9; z<=9; z++) for (int x=-9; x<=9; x++) {
                if (!cell(cx+x,cz+z)) continue;
                float px=ox+x*cellSize, pz=oz+z*cellSize;
                float fade = Math.max(0, 1-(float)Math.sqrt(x*x+z*z)/11);
                float alpha = 0.72f * Math.min(1, fade*3);
                float light = Settings.shading ? (shift == 0 ? 0.83f : 0.94f) : 1;
                vertex(b,m,px,y,pz,light,light,light,alpha);
                vertex(b,m,px+cellSize,y,pz,light,light,light,alpha);
                vertex(b,m,px+cellSize,y,pz+cellSize,light,light,light,alpha);
                vertex(b,m,px,y,pz+cellSize,light,light,light,alpha);
                if (Settings.shading) {
                    if (!cell(cx+x,cz+z-1)) side(b,m,px,y,pz,px+cellSize,pz,alpha);
                    if (!cell(cx+x,cz+z+1)) side(b,m,px+cellSize,y,pz+cellSize,px,pz+cellSize,alpha);
                    if (!cell(cx+x-1,cz+z)) side(b,m,px,y,pz+cellSize,px,pz,alpha);
                    if (!cell(cx+x+1,cz+z)) side(b,m,px+cellSize,y,pz,px+cellSize,pz+cellSize,alpha);
                }
            }
            BufferUploader.drawWithShader(b.end());
        } finally { end(); }
    }
    private static void side(BufferBuilder b, Matrix4f m, float x, float y, float z, float xx, float zz, float a) {
        vertex(b,m,x,y,z,0.7f,0.7f,0.7f,a);
        vertex(b,m,xx,y,zz,0.7f,0.7f,0.7f,a);
        vertex(b,m,xx,y+3,zz,0.85f,0.85f,0.85f,a);
        vertex(b,m,x,y+3,z,0.85f,0.85f,0.85f,a);
    }
}
