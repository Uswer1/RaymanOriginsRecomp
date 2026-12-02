struct VSOut { float4 pos : SV_Position; float2 uv : TEXCOORD0; };
Texture2D tex : register(t0);
SamplerState smp : register(s0);
struct PC { float2 uvScale; float2 flags; };
[[vk::push_constant]] ConstantBuffer<PC> pc;
float4 main(VSOut i) : SV_Target {
  // Sample only the region the game drew into (the frame image can be larger than
  // the drawn area) and flip V (this build's frames come out mirrored vertically).
  float2 uv = float2(i.uv.x, 1.0 - i.uv.y) * pc.uvScale;
  float4 c = tex.Sample(smp, uv);
  // Optional channel swap, decided at runtime from the swapchain format instead of
  // being hardcoded, so another GPU's RGBA/BGRA layout stays correct.
  if (pc.flags.x > 0.5) c = c.bgra;
  return c;
}
