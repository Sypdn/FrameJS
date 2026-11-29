package com.syaepuddin.framejs.data.model;

/**
 * Menyediakan kode sampel JavaScript untuk animasi HTML5 Canvas.
 */
public class SampleTemplates {

    public static final String TEXT_ANIMATION =
            "// Template 1: Animasi Teks Pulsasi & Rotasi\n" +
            "const canvas = document.getElementById('canvas');\n" +
            "const ctx = canvas.getContext('2d');\n" +
            "\n" +
            "function drawFrame() {\n" +
            "  const width = canvas.width;\n" +
            "  const height = canvas.height;\n" +
            "  const t = performance.now() / 1000;\n" +
            "\n" +
            "  // Clear Background\n" +
            "  ctx.fillStyle = '#0F172A';\n" +
            "  ctx.fillRect(0, 0, width, height);\n" +
            "\n" +
            "  // Glow Circle\n" +
            "  const radius = 100 + Math.sin(t * 3) * 30;\n" +
            "  ctx.beginPath();\n" +
            "  ctx.arc(width / 2, height / 2, radius, 0, Math.PI * 2);\n" +
            "  ctx.fillStyle = 'rgba(99, 102, 241, 0.3)';\n" +
            "  ctx.fill();\n" +
            "\n" +
            "  // Text Rotation\n" +
            "  ctx.save();\n" +
            "  ctx.translate(width / 2, height / 2);\n" +
            "  ctx.rotate(t * 0.5);\n" +
            "  ctx.font = 'bold 64px sans-serif';\n" +
            "  ctx.fillStyle = '#F8FAFC';\n" +
            "  ctx.textAlign = 'center';\n" +
            "  ctx.textBaseline = 'middle';\n" +
            "  ctx.fillText('FrameJS Native', 0, 0);\n" +
            "  ctx.restore();\n" +
            "\n" +
            "  requestAnimationFrame(drawFrame);\n" +
            "}\n" +
            "\n" +
            "requestAnimationFrame(drawFrame);\n";

    public static final String BAR_CHART =
            "// Template 2: Grafik Batang Bergerak\n" +
            "const canvas = document.getElementById('canvas');\n" +
            "const ctx = canvas.getContext('2d');\n" +
            "\n" +
            "const bars = [\n" +
            "  { label: 'Jan', color: '#6366F1' },\n" +
            "  { label: 'Feb', color: '#38BDF8' },\n" +
            "  { label: 'Mar', color: '#10B981' },\n" +
            "  { label: 'Apr', color: '#F59E0B' },\n" +
            "  { label: 'Mei', color: '#F43F5E' }\n" +
            "];\n" +
            "\n" +
            "function drawFrame() {\n" +
            "  const width = canvas.width;\n" +
            "  const height = canvas.height;\n" +
            "  const t = performance.now() / 1000;\n" +
            "\n" +
            "  ctx.fillStyle = '#0F172A';\n" +
            "  ctx.fillRect(0, 0, width, height);\n" +
            "\n" +
            "  const barWidth = width / (bars.length * 2);\n" +
            "  const maxHeight = height * 0.6;\n" +
            "\n" +
            "  bars.forEach((bar, index) => {\n" +
            "    const val = (Math.sin(t * 2 + index) + 1) / 2;\n" +
            "    const barH = val * maxHeight;\n" +
            "    const x = barWidth + index * (barWidth * 2);\n" +
            "    const y = height * 0.8 - barH;\n" +
            "\n" +
            "    ctx.fillStyle = bar.color;\n" +
            "    ctx.fillRect(x, y, barWidth, barH);\n" +
            "\n" +
            "    ctx.fillStyle = '#94A3B8';\n" +
            "    ctx.font = '24px sans-serif';\n" +
            "    ctx.textAlign = 'center';\n" +
            "    ctx.fillText(bar.label, x + barWidth / 2, height * 0.85);\n" +
            "  });\n" +
            "\n" +
            "  requestAnimationFrame(drawFrame);\n" +
            "}\n" +
            "\n" +
            "requestAnimationFrame(drawFrame);\n";

    public static final String PARTICLE_SYSTEM =
            "// Template 3: Sistem Partikel Jaringan\n" +
            "const canvas = document.getElementById('canvas');\n" +
            "const ctx = canvas.getContext('2d');\n" +
            "\n" +
            "const count = 40;\n" +
            "const particles = [];\n" +
            "for (let i = 0; i < count; i++) {\n" +
            "  particles.push({\n" +
            "    x: Math.random() * 1920,\n" +
            "    y: Math.random() * 1080,\n" +
            "    vx: (Math.random() - 0.5) * 4,\n" +
            "    vy: (Math.random() - 0.5) * 4\n" +
            "  });\n" +
            "}\n" +
            "\n" +
            "function drawFrame() {\n" +
            "  const w = canvas.width;\n" +
            "  const h = canvas.height;\n" +
            "  ctx.fillStyle = '#090D16';\n" +
            "  ctx.fillRect(0, 0, w, h);\n" +
            "\n" +
            "  // Update & Draw\n" +
            "  for (let i = 0; i < count; i++) {\n" +
            "    let p = particles[i];\n" +
            "    p.x += p.vx;\n" +
            "    p.y += p.vy;\n" +
            "    if (p.x < 0 || p.x > w) p.vx *= -1;\n" +
            "    if (p.y < 0 || p.y > h) p.vy *= -1;\n" +
            "\n" +
            "    ctx.fillStyle = '#6366F1';\n" +
            "    ctx.beginPath();\n" +
            "    ctx.arc(p.x, p.y, 4, 0, Math.PI * 2);\n" +
            "    ctx.fill();\n" +
            "\n" +
            "    for (let j = i + 1; j < count; j++) {\n" +
            "      let p2 = particles[j];\n" +
            "      let dist = Math.hypot(p.x - p2.x, p.y - p2.y);\n" +
            "      if (dist < 200) {\n" +
            "        ctx.strokeStyle = `rgba(99, 102, 241, ${1 - dist / 200})`;\n" +
            "        ctx.lineWidth = 1.5;\n" +
            "        ctx.beginPath();\n" +
            "        ctx.moveTo(p.x, p.y);\n" +
            "        ctx.lineTo(p2.x, p2.y);\n" +
            "        ctx.stroke();\n" +
            "      }\n" +
            "    }\n" +
            "  }\n" +
            "\n" +
            "  requestAnimationFrame(drawFrame);\n" +
            "}\n" +
            "\n" +
            "requestAnimationFrame(drawFrame);\n";
}
