package com.example.core.storage

data class ProjectTemplate(
    val id: String,
    val title: String,
    val category: String,
    val description: String,
    val files: Map<String, String>
)

object ProjectTemplates {
    val allTemplates: List<ProjectTemplate> = listOf(
        ProjectTemplate(
            id = "html_css_js_starter",
            title = "HTML/CSS/JavaScript Starter",
            category = "Starter",
            description = "Modern interactive web app starter with structured CSS variables and DOM scripting.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Webforge Starter</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <main class="shell">
    <header class="hero">
      <span class="badge">Webforge Ready</span>
      <h1>Interactive Web Starter</h1>
      <p>Edit HTML, CSS, and JavaScript live with instant preview and console diagnostics.</p>
      <div class="actions">
        <button id="counterBtn" class="btn primary">Clicks: 0</button>
        <button id="themeBtn" class="btn secondary">Toggle Accent</button>
      </div>
    </header>
    <section class="grid" id="featureGrid"></section>
  </main>
  <script src="script.js"></script>
</body>
</html>
""",
                "style.css" to """:root {
  --bg: #0b1020;
  --card: #151e35;
  --accent: #8b5cf6;
  --cyan: #22d3ee;
  --text: #f8fafc;
  --muted: #94a3b8;
}

* { box-sizing: border-box; margin: 0; padding: 0; }

body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
  background: radial-gradient(circle at top right, #1b2547, var(--bg));
  color: var(--text);
  min-height: 100vh;
  padding: 24px 16px;
}

.shell { max-width: 780px; margin: 0 auto; display: grid; gap: 20px; }

.hero {
  background: var(--card);
  border: 1px solid rgba(139, 92, 246, 0.35);
  border-radius: 18px;
  padding: 24px;
}

.badge {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  color: var(--cyan);
  background: rgba(34, 211, 238, 0.14);
  padding: 4px 10px;
  border-radius: 999px;
  margin-bottom: 12px;
}

h1 { font-size: 1.75rem; margin-bottom: 8px; }
p { color: var(--muted); line-height: 1.5; margin-bottom: 18px; }

.actions { display: flex; flex-wrap: wrap; gap: 10px; }

.btn {
  border: none;
  border-radius: 10px;
  padding: 10px 16px;
  font-weight: 600;
  cursor: pointer;
}

.btn.primary { background: var(--accent); color: white; }
.btn.secondary { background: rgba(255,255,255,0.08); color: var(--text); }

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 12px;
}

.card {
  background: var(--card);
  border: 1px solid rgba(255,255,255,0.08);
  border-radius: 14px;
  padding: 16px;
}
.card h3 { color: var(--cyan); margin-bottom: 6px; font-size: 1rem; }
.card p { margin: 0; font-size: 0.9rem; }
""",
                "script.js" to """const features = [
  { title: "HTML5 Semantic Core", desc: "Clean accessible markup ready for mobile & desktop." },
  { title: "CSS3 Grid & Tokens", desc: "Custom properties for instant theme adjustments." },
  { title: "Live JS Console", desc: "Console logs and errors stream directly to Webforge." }
];

let count = 0;
let altAccent = false;

const grid = document.getElementById("featureGrid");
features.forEach(item => {
  const card = document.createElement("article");
  card.className = "card";
  card.innerHTML = "<h3>" + item.title + "</h3><p>" + item.desc + "</p>";
  grid.appendChild(card);
});

document.getElementById("counterBtn").addEventListener("click", (e) => {
  count++;
  e.target.textContent = "Clicks: " + count;
  console.log("Counter updated:", count);
});

document.getElementById("themeBtn").addEventListener("click", () => {
  altAccent = !altAccent;
  document.documentElement.style.setProperty("--accent", altAccent ? "#22d3ee" : "#8b5cf6");
  console.info("Accent switched to", altAccent ? "cyan" : "violet");
});
""",
                "README.md" to "# Webforge Starter Project\n\nBuilt locally with Webforge Mobile IDE.\n"
            )
        ),
        ProjectTemplate(
            id = "blank_html",
            title = "Blank HTML Project",
            category = "Minimal",
            description = "Clean single-page HTML5 boilerplate ready for quick experiments.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Blank Project</title>
</head>
<body>
  <h1>Hello, Webforge!</h1>
  <p>Start editing index.html to build your site.</p>
</body>
</html>
"""
            )
        ),
        ProjectTemplate(
            id = "basic_website",
            title = "Basic Website",
            category = "Multi-page",
            description = "Classic multi-page site with header navigation, pages folder, and shared stylesheet.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Basic Website</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <nav class="navbar">
    <strong>NovaSite</strong>
    <div class="links">
      <a href="index.html">Home</a>
      <a href="pages/about.html">About</a>
    </div>
  </nav>
  <main class="container">
    <h1>Welcome to NovaSite</h1>
    <p>A crisp multi-page HTML & CSS starter organized cleanly into pages and assets.</p>
  </main>
</body>
</html>
""",
                "pages/about.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>About - NovaSite</title>
  <link rel="stylesheet" href="../style.css" />
</head>
<body>
  <nav class="navbar">
    <strong>NovaSite</strong>
    <div class="links">
      <a href="../index.html">Home</a>
      <a href="about.html">About</a>
    </div>
  </nav>
  <main class="container">
    <h1>About Us</h1>
    <p>Crafted directly on Android with Webforge.</p>
  </main>
</body>
</html>
""",
                "style.css" to """body { font-family: system-ui, sans-serif; margin: 0; background: #f8fafc; color: #0f172a; }
.navbar { display: flex; justify-content: space-between; align-items: center; padding: 16px 24px; background: #1e293b; color: white; }
.links a { color: #cbd5e1; text-decoration: none; margin-left: 16px; }
.container { max-width: 720px; margin: 40px auto; padding: 0 20px; }
"""
            )
        ),
        ProjectTemplate(
            id = "responsive_landing",
            title = "Responsive Landing Page",
            category = "Marketing",
            description = "High-converting product landing page with hero, pricing tiers, and interactive CTA.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>PulseFlow — Ship Faster</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <header class="hero">
    <h1>Automate Your Release Pipeline</h1>
    <p>Zero-friction previews, instant rollbacks, and developer-first telemetry.</p>
    <button id="ctaBtn">Start Free Trial</button>
  </header>
  <section class="pricing">
    <div class="tier"><h3>Starter</h3><p class="price">$0</p><p>Up to 3 projects</p></div>
    <div class="tier featured"><h3>Pro</h3><p class="price">$19</p><p>Unlimited previews & team seats</p></div>
  </section>
  <script src="script.js"></script>
</body>
</html>
""",
                "style.css" to """body { margin: 0; font-family: system-ui, sans-serif; background: #0f172a; color: #f8fafc; }
.hero { text-align: center; padding: 56px 20px; background: linear-gradient(135deg, #312e81, #0f172a); }
.hero h1 { font-size: 2rem; margin-bottom: 12px; }
.hero p { color: #cbd5e1; margin-bottom: 20px; }
button { background: #22d3ee; color: #082f49; border: none; padding: 12px 24px; border-radius: 10px; font-weight: 700; cursor: pointer; }
.pricing { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; max-width: 720px; margin: 32px auto; padding: 0 20px; }
.tier { background: #1e293b; border-radius: 16px; padding: 24px; text-align: center; }
.tier.featured { border: 2px solid #8b5cf6; }
.price { font-size: 2rem; font-weight: 800; margin: 8px 0; color: #22d3ee; }
""",
                "script.js" to """document.getElementById("ctaBtn").addEventListener("click", () => {
  alert("Trial workspace initialized!");
  console.log("CTA clicked");
});
"""
            )
        ),
        ProjectTemplate(
            id = "portfolio_website",
            title = "Portfolio Website",
            category = "Personal",
            description = "Clean creative developer portfolio with filterable project showcase.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Alex Rivera — Frontend Engineer</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <main class="wrap">
    <header>
      <h1>Alex Rivera</h1>
      <p class="role">Design-minded Frontend Engineer</p>
    </header>
    <section class="projects">
      <article class="work"><h3>Orbit UI Kit</h3><p>Accessible component library in CSS & Vanilla JS.</p></article>
      <article class="work"><h3>SnapChart</h3><p>Lightweight SVG data visualization engine.</p></article>
    </section>
  </main>
</body>
</html>
""",
                "style.css" to """body { margin: 0; font-family: system-ui, sans-serif; background: #111827; color: #f9fafb; }
.wrap { max-width: 720px; margin: 0 auto; padding: 36px 20px; }
.role { color: #a78bfa; margin-top: 6px; }
.projects { display: grid; gap: 14px; margin-top: 28px; }
.work { background: #1f2937; padding: 20px; border-radius: 14px; border-left: 4px solid #22d3ee; }
"""
            )
        ),
        ProjectTemplate(
            id = "business_website",
            title = "Business Website",
            category = "Corporate",
            description = "Structured agency/company website with services, highlights, and contact form.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Apex Digital Studio</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <header class="top"><h2>Apex Digital</h2></header>
  <main class="content">
    <h1>Strategy, Design & Web Engineering</h1>
    <p>Helping ambitious teams launch resilient digital products.</p>
    <form id="contactForm">
      <input type="text" placeholder="Your Name" required />
      <input type="email" placeholder="Work Email" required />
      <button type="submit">Request Consultation</button>
    </form>
  </main>
  <script>
    document.getElementById("contactForm").addEventListener("submit", function(e) {
      e.preventDefault();
      console.log("Inquiry submitted");
      alert("Thank you! We will respond within 24 hours.");
    });
  </script>
</body>
</html>
""",
                "style.css" to """body { margin: 0; font-family: system-ui, sans-serif; background: #f8fafc; color: #1e293b; }
.top { padding: 18px 24px; background: #0f172a; color: white; }
.content { max-width: 640px; margin: 36px auto; padding: 0 20px; }
form { display: grid; gap: 12px; margin-top: 24px; }
input, button { padding: 12px; border-radius: 8px; border: 1px solid #cbd5e1; font-size: 1rem; }
button { background: #7048e8; color: white; border: none; font-weight: 600; cursor: pointer; }
"""
            )
        ),
        ProjectTemplate(
            id = "blog_website",
            title = "Blog Website",
            category = "Publishing",
            description = "Editorial blog layout with typography focus and article cards.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Signal & Craft Blog</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <main class="editorial">
    <h1>Signal &amp; Craft</h1>
    <article class="post">
      <time>Dec 2026</time>
      <h2>Designing Fast Mobile Web Interfaces</h2>
      <p>Why minimal bundle sizes, semantic HTML, and fluid CSS grid still win on mobile.</p>
    </article>
    <article class="post">
      <time>Nov 2026</time>
      <h2>Modern CSS Variables in Practice</h2>
      <p>Architecting maintainable light and dark themes without build-step complexity.</p>
    </article>
  </main>
</body>
</html>
""",
                "style.css" to """body { margin: 0; font-family: Georgia, serif; background: #fffdf9; color: #1c1917; }
.editorial { max-width: 680px; margin: 40px auto; padding: 0 20px; }
.post { padding: 20px 0; border-bottom: 1px solid #e7e5e4; }
time { font-family: system-ui, sans-serif; font-size: 0.8rem; color: #78716c; text-transform: uppercase; }
"""
            )
        ),
        ProjectTemplate(
            id = "dashboard_ui",
            title = "Dashboard UI",
            category = "Web App",
            description = "Analytics & operations dashboard UI with KPI cards and dynamic JS filtering.",
            files = mapOf(
                "index.html" to """<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Metrics Console</title>
  <link rel="stylesheet" href="style.css" />
</head>
<body>
  <main class="dash">
    <header class="bar">
      <h2>Metrics Console</h2>
      <select id="rangeSelect">
        <option value="7d">Last 7 Days</option>
        <option value="30d">Last 30 Days</option>
      </select>
    </header>
    <section class="kpis" id="kpiCards"></section>
  </main>
  <script src="script.js"></script>
</body>
</html>
""",
                "style.css" to """body { margin: 0; font-family: system-ui, sans-serif; background: #0b1020; color: #f8fafc; padding: 20px; }
.dash { max-width: 820px; margin: 0 auto; }
.bar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
select { background: #18243a; color: white; border: 1px solid #334155; padding: 8px 12px; border-radius: 8px; }
.kpis { display: grid; grid-template-columns: repeat(auto-fit, minmax(180px, 1fr)); gap: 14px; }
.kpi { background: #111a2e; border: 1px solid #1e293b; border-radius: 14px; padding: 18px; }
.val { font-size: 1.75rem; font-weight: 700; color: #22d3ee; margin-top: 6px; }
""",
                "script.js" to """const data = {
  "7d": [
    { label: "Active Users", value: "12,480" },
    { label: "Conversion", value: "4.6%" },
    { label: "Avg Latency", value: "42ms" }
  ],
  "30d": [
    { label: "Active Users", value: "48,910" },
    { label: "Conversion", value: "5.1%" },
    { label: "Avg Latency", value: "39ms" }
  ]
};

function render(range) {
  const container = document.getElementById("kpiCards");
  container.innerHTML = "";
  data[range].forEach(item => {
    const el = document.createElement("div");
    el.className = "kpi";
    el.innerHTML = "<div>" + item.label + "</div><div class='val'>" + item.value + "</div>";
    container.appendChild(el);
  });
}

document.getElementById("rangeSelect").addEventListener("change", (e) => render(e.target.value));
render("7d");
"""
            )
        )
    )
}
