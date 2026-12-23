---
name: "Nexora Nursing ERP"
description: "A clean, authoritative healthcare-education design system for NEXORA COLLEGE OF NURSING, pairing Deep Navy Blue and Healthcare Teal with crisp geometric typography on light clinical surfaces."
---

## Overview

The **Nexora Nursing ERP** design system is built for **NEXORA COLLEGE OF NURSING**, an Android-first nursing college management platform spanning admissions, academics, clinical postings, examinations, fee ledgers, library operations, and printable A4 institutional documents.

Its visual personality is **Corporate / Modern** with **Clinical Minimalism**: authoritative, calm, and structured. White cards (`#FFFFFF`) rest on a cool clinical-slate canvas (`#F5F7FA`), anchored by **Deep Navy Blue** (`#15345B`) for institutional trust and **Healthcare Teal** (`#159C9A`) for active healthcare-education workflows. Every screen prioritizes scannable hierarchy, generous touch targets (`48px` minimum on Android), and clear role-based density.

### Do's and Don'ts
- **Do** always write the institution name in full uppercase as **NEXORA COLLEGE OF NURSING**.
- **Do** use `tabular-nums` for all admission numbers, roll numbers, fee amounts (`₹`), attendance percentages, and dates.
- **Do** keep forms and dashboards uncluttered with clear visual grouping, subtle `1px` borders, and soft shadows.
- **Don't** use generic Tailwind color classes (`bg-blue-500`, `text-gray-600`) or arbitrary hex values.
- **Don't** use gradients, glassmorphism, `backdrop-blur`, or decorative pulsing dots.
- **Don't** invent real college addresses, university affiliations, or registration numbers on documents; always use clearly marked editable placeholders.

## Colors

The palette preserves the exact institutional brand colors of **NEXORA COLLEGE OF NURSING** paired with contrast-verified tonal spreads for containers, borders, and status indicators.

- **Primary (`#15345B`)**: Deep Navy Blue used for primary CTAs, top app bars, active navigation indicators, and institutional headers.
- **Secondary (`#159C9A`)**: Healthcare Teal used for secondary actions, progress indicators, clinical badges, and active course tags. Pair `#159C9A` fills with dark `#00201F` text (`on-secondary`), and use `secondary-30` (`#00504E`) for teal text on white surfaces.
- **Surfaces (`#F5F7FA` & `#FFFFFF`)**: Cool slate background (`background`) with crisp white elevated cards (`surface`) and subtle `outline-variant` (`#E0E2EC`) borders.
- **Status (`#16865B`, `#E5A323`, `#D94A4A`)**: Semantic-only colors for verified/pass (`success`), pending/backlog (`warning`), and overdue/failed (`error`).

```yaml
colors:
  primary: "#15345B"
  on-primary: "#FFFFFF"
  primary-container: "#D5E3FF"
  on-primary-container: "#001C3B"
  primary-95: "#EBF1FF"
  primary-30: "#2B4770"
  secondary: "#159C9A"
  on-secondary: "#00201F"
  secondary-container: "#AEFFFC"
  on-secondary-container: "#00201F"
  secondary-30: "#00504E"
  secondary-40: "#006A68"
  background: "#F5F7FA"
  on-background: "#172B4D"
  surface: "#FFFFFF"
  on-surface: "#172B4D"
  surface-container-low: "#F1F0F4"
  surface-container: "#EEF0FA"
  on-surface-variant: "#43474E"
  secondary-text: "#718096"
  outline: "#74777F"
  outline-variant: "#E0E2EC"
  success: "#16865B"
  on-success: "#FFFFFF"
  success-container: "#BFFFDA"
  on-success-container: "#002113"
  warning: "#E5A323"
  on-warning: "#281900"
  warning-container: "#FFEEDA"
  on-warning-container: "#432C00"
  error: "#D94A4A"
  on-error: "#111111"
  error-container: "#FFDAD6"
  on-error-container: "#410002"
```

## Typography

Typography pairs **Wix Madefor Display** for crisp institutional headings with **Instrument Sans** for highly legible Android UI copy, forms, and dense ERP tables, and **Red Hat Mono** for student IDs, roll numbers, certificate numbers, and fee receipt codes.

```yaml
typography:
  display-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 42px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 20px
    fontWeight: 600
    lineHeight: 26px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 21px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.1px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.4px
  mono-md:
    fontFamily: "Red Hat Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0.2px
```

## Layout & Spacing

Mobile screens use a **4-column Android fluid grid** (`390px` reference viewport) with `16px` horizontal page padding and `12px`–`16px` vertical gaps between cards. Printable A4 documents use a fixed `794px` portrait layout with formal institutional margins. All spacing follows a strict `4px` base grid.

```yaml
spacing:
  xs: 4px
  sm: 8px
  md: 12px
  lg: 16px
  xl: 24px
  2xl: 32px
  section: 24px
```

## Elevation & Depth

Hierarchy relies on **tonal surface contrast** (`#F5F7FA` canvas beneath `#FFFFFF` cards) reinforced by subtle `1px` `outline-variant` (`#E0E2EC`) borders and minimal ambient shadows (`0 1px 3px rgba(21, 52, 91, 0.06)`). Top app bars and sticky bottom navigation bars sit at `z-30` with a crisp `1px` divider rather than heavy drop shadows.

## Shapes

Rounded, approachable Android Material 3 geometry balances institutional authority with modern mobile usability. Cards use `12px` (`md`), primary buttons and inputs use `10px` (`DEFAULT`), status pills use `full`, and printable A4 certificates use crisp `2px`–`4px` (`sm`) formal corners.

```yaml
rounded:
  sm: 4px
  DEFAULT: 10px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions are crisp, predictable, and understated—supporting rapid data entry for faculty, accountants, and office staff. Button presses and tab switches resolve in `120ms`, while bottom sheets and navigation drawers enter smoothly over `220ms` with standard deceleration.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone**: Institutional, clear, and supportive—never casual or buzzword-heavy.
- **Capitalization**: Title Case for screen headers and navigation tabs; Sentence case for form labels, helper text, and empty states; ALL CAPS strictly for **NEXORA COLLEGE OF NURSING** and formal certificate headers.
- **Action Labels**: Specific verb-object labels (`Verify Documents`, `Record Payment`, `Generate Admit Card`, `Submit Admission`), never generic `OK` or `Submit`.
- **Formats**: Indian numbering system (`₹1,25,000`) for fees, `DD MMM YYYY` for dates, and `ANM`, `GNM`, `B.Sc Nursing` for course codes.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Table** → `@components/table.html` — `table-standard`, `table-interactive`, `table-selectable`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
