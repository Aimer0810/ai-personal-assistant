# Futuristic AI Workbench UI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Restyle the Vue frontend into a dark futuristic AI workbench with polished navigation, a redesigned home page, and fixed visible Chinese mojibake in touched files.

**Architecture:** Keep the current Vue component structure. Update shared design tokens in global CSS, then rebuild the navigation rail and home page around those tokens without changing service calls, routing state, or store contracts.

**Tech Stack:** Vue 3, Vite, scoped component CSS, plain SVG icons, existing Pinia/auth services.

---

## File Structure

- Modify `frontend/src/assets/main.css`: global color tokens, background system, motion, scrollbars, focus states, responsive helpers.
- Modify `frontend/src/components/NavRail.vue`: navigation labels, brand presentation, active state styling, responsive rail behavior.
- Modify `frontend/src/components/HomePage.vue`: AI command center layout, quick prompt, status cards, Bento feature cards, readable Chinese text.
- Modify `frontend/src/App.vue`: fix the mojibake comment and ensure the quick-send logic remains readable.

## Task 1: Global Visual System

**Files:**
- Modify: `frontend/src/assets/main.css`

- [ ] **Step 1: Replace the global design tokens**

Set dark-first CSS variables for background, glass panels, text, borders, accent colors, shadows, and motion timing.

- [ ] **Step 2: Update the app background**

Use a deep navy base, subtle grid texture, and soft radial light fields through `.bg-animated`.

- [ ] **Step 3: Add accessibility motion handling**

Add `prefers-reduced-motion` rules that disable long-running animation and smooth transitions.

- [ ] **Step 4: Verify CSS syntax**

Run `npm run build` from `frontend`. Expected: Vite build completes without CSS parse errors.

## Task 2: Navigation Rail

**Files:**
- Modify: `frontend/src/components/NavRail.vue`

- [ ] **Step 1: Replace corrupted labels**

Use clear Chinese labels: 首页, 对话, 知识库, 搜索, 计算器, 天气, 地图, 资讯, 订阅.

- [ ] **Step 2: Redesign the brand and user areas**

Use "灵枢 AI" as the product name, keep the current user prop, and preserve the existing `update:modelValue` and `logout` events.

- [ ] **Step 3: Restyle item states**

Implement glass navigation items with stable hover, active indicator, and visible focus state.

- [ ] **Step 4: Verify behavior**

Clicking every item should still update `modelValue`; logout should still emit `logout`.

## Task 3: Home Command Center

**Files:**
- Modify: `frontend/src/components/HomePage.vue`

- [ ] **Step 1: Replace corrupted Chinese copy**

Use readable Chinese for title, subtitle, input placeholder, helper text, card titles, card descriptions, and tips.

- [ ] **Step 2: Preserve quick-send behavior**

Keep `quickQuery`, `goChat`, and the `send-quick` emit contract unchanged.

- [ ] **Step 3: Add command-center sections**

Create hero, quick prompt, status cards, Bento feature grid, and guidance panel using existing Vue data arrays.

- [ ] **Step 4: Add responsive styles**

Use two-column desktop layout where useful and single-column mobile layout below 860px.

## Task 4: Quick-Send Comment Cleanup

**Files:**
- Modify: `frontend/src/App.vue`

- [ ] **Step 1: Fix the corrupted inline comment**

Replace the mojibake comment in `onSendQuick` with a readable Chinese comment.

- [ ] **Step 2: Preserve behavior**

Keep `store.pendingMessage = msg` exactly as the quick-send handoff.

## Task 5: Verification

**Files:**
- Read: `frontend/package.json`

- [ ] **Step 1: Build the frontend**

Run `npm run build` from `frontend`. Expected: Vite reports a successful production build.

- [ ] **Step 2: Start the local dev server**

Run `npm run dev -- --host 127.0.0.1` from `frontend`. Expected: Vite prints a local URL.

- [ ] **Step 3: Inspect for obvious layout issues**

Open or inspect the served page if available. Confirm the home page and navigation render without horizontal overflow, overlapping text, or blank main content.
