# Futuristic AI Workbench UI Design

## Goal

Upgrade the Vue frontend into a dark, futuristic AI workbench suitable for a proactive personal assistant demo. The interface should feel more polished and product-like while remaining stable, readable, and easy to present.

## Scope

- Restyle the global visual system in `frontend/src/assets/main.css`.
- Redesign the left navigation in `frontend/src/components/NavRail.vue`.
- Redesign the home page in `frontend/src/components/HomePage.vue`.
- Fix visible Chinese mojibake in the touched UI files.

The implementation will not redesign every tool page in this pass. Existing pages should inherit the darker design tokens where possible without behavior changes.

## Visual Direction

Use a dark glassmorphism AI dashboard style:

- Background: deep navy/near-black base with subtle grid texture and soft radial light fields.
- Accent: cyan and emerald highlights for active states, primary actions, and status elements.
- Cards: translucent panels with blur, fine borders, and restrained glow.
- Typography: clean system sans stack with stronger hierarchy and tighter dashboard-like spacing.
- Motion: subtle hover lift, border glow, and short transitions only.

Avoid heavy animation, low-contrast glass, decorative clutter, and one-note purple/blue gradients.

## Home Page

The home page becomes an AI command center:

- Hero area with a clear Chinese welcome title and concise product description.
- Large prompt input for quick questions, with a stable send button and helper text.
- Compact status strip for assistant capabilities, knowledge retrieval, online search, and automation.
- Bento-style feature grid for chat, knowledge base, search, calculator, weather, map, digest, and subscriptions.
- Guidance panel explaining that tools can be used independently or called by the assistant during chat.

## Navigation

The navigation rail becomes a glass control surface:

- Dark translucent rail with blurred background and clear border.
- Product brand block named "灵枢 AI" with "Proactive Assistant" subtitle.
- Active item uses cyan/emerald accent, inner glow, and left indicator.
- User block at the bottom shows avatar, username, and a refined logout action.
- Navigation remains keyboard and pointer friendly.

## Accessibility And Responsiveness

- Maintain high contrast for all primary text.
- Preserve visible focus states.
- Keep hover effects from changing layout.
- Support desktop first, with responsive single-column behavior on narrower screens.
- Respect `prefers-reduced-motion`.

## Verification

- Run the frontend build.
- Start the Vite dev server if possible.
- Inspect the UI in browser or with available local tooling for layout issues.
