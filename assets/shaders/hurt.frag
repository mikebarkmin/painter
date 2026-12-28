// The arena when the painter is hit, as if they were fading out of consciousness: darkness closes
// in from the edges, the picture blurs and loses its colour, all fading with strength. With little
// health left a weaker darkness keeps pulsing like a heartbeat.
uniform float strength;

void main() {
  vec2 d = uv - 0.5;
  // round in the window, not in the stretched picture
  vec2 r = d * vec2(resolution.x / resolution.y, 1.0);

  // a soft blur, wider the stronger the hit, more towards the edges
  float spread = (1.5 + 3.5 * length(r)) * strength / resolution.y;
  vec4 c = texture(costume, uv) * 0.4;
  c += texture(costume, uv + vec2(spread, 0.0)) * 0.15;
  c += texture(costume, uv - vec2(spread, 0.0)) * 0.15;
  c += texture(costume, uv + vec2(0.0, spread)) * 0.15;
  c += texture(costume, uv - vec2(0.0, spread)) * 0.15;

  float grey = dot(c.rgb, vec3(0.3, 0.59, 0.11));
  c.rgb = mix(c.rgb, vec3(grey), 0.55 * strength);

  // the darkness: its edge moves in as strength grows
  float reach = mix(1.1, 0.35, strength);
  float dark = smoothstep(reach - 0.45, reach, length(r) * 1.25);
  c.rgb *= 1.0 - clamp(dark * (0.55 + 0.45 * strength) + 0.12 * strength, 0.0, 1.0);
  color = c;
}
