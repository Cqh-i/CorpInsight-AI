# Engineering Coding Challenge

## Company Snapshot Generator

---

## Objective

Build a **web application** where a user can input a company name or ticker, and the app calls an AI model API to gather the required data, then produces a **downloadable Company Snapshot document** (PDF, DOCX, or PPTX — your choice).

The output should match the structure and layout shown in the reference file (`Intel_Snapshot_Reference.pdf`). The reference contains three sections arranged in a specific layout (see Layout Requirements below).

---

## Requirements

### Web Interface

- A simple web page with:
  - An input field for the company name or ticker (e.g., `NVDA`, `Apple`, `腾讯`, `BYD`, `Samsung`)
  - A button to trigger generation
  - A loading state while the AI model processes
  - A download link or automatic download of the generated document
- Tech stack is your choice (React, Vue, plain HTML, Next.js, Flask, etc.)
- No authentication required — this is a single-user tool

### Company Coverage

- The tool should support public companies. It can focus on US companies, Chinese companies, or both — your choice.
- Input and output language are up to you — English-only, Chinese-only, or multilingual are all acceptable.

### Layout Requirements

The three sections must be arranged in a **specific layout**, as shown in the reference file:

```
┌─────────────────────────────────────────────────────────┐
│                                                         │
│   Employees & Location          (empty / whitespace)    │
│   ─────────────────────                                 │
│   85,100+ total employees                               │
│   Founded in year 1968                                  │
│   Headquartered in Santa Clara, CA                      │
│                                                         │
│   Select Customers                                      │
│   ─────────────────────                                 │
│   [Logo] [Logo] [Logo]                                  │
│   [Logo] [Logo] [Logo]                                  │
│                                                         │
│                            ─────────────────────────    │
│                            Revenue Composition          │
│                            ─────────────────────────    │
│                            [Pie Chart]  Legend:          │
│                              46%        ■ Segment A     │
│                              25%        ■ Segment B     │
│                              24%        ■ Segment C     │
│                               5%        ■ Segment D     │
│                                                         │
└─────────────────────────────────────────────────────────┘
```

- **Top-left**: Employees & Location, followed by Select Customers (with logo grid) — stacked vertically
- **Bottom-right**: Revenue Composition with pie chart and labeled legend
- The two areas should not overlap — the layout should feel balanced with appropriate whitespace

This layout is a hard requirement, not a suggestion.

### Data to Gather

Call an AI model API (Claude, OpenAI, Gemini, DeepSeek, Qwen/通义千问, Kimi/月之暗面, etc.) — optionally combined with other data sources — to retrieve and structure the following:

| Section | Data needed |
|---------|------------|
| **Employees & Location** | Total employee count, founding year, headquarters city/state/country |
| **Select Customers** | Notable customers with their company logos displayed as images |
| **Revenue Composition** | Business segment names with percentage breakdown, rendered as a pie chart with a labeled legend |

### Customer Logos

The reference document displays customer logos (Microsoft, AWS, Google, Meta, HP, Dell Technologies) as images in a grid. Your output must also display customer logos as images, not just text names.

Display up to 6 customer logos. If fewer than 6 customers are available, show however many you have.

If a logo cannot be fetched for a given customer, fall back to displaying the company name as text.

---

## Output Document

- A single document in your chosen format (PDF, DOCX, or PPTX)
- Must follow the layout specified above: **Employees & Location + Select Customers on the top-left**, **Revenue Composition on the bottom-right**
- Customer logos displayed as images; show as many as available, up to 6
- Revenue composition rendered as a pie chart with percentage labels and a legend showing segment names
- Filename should be descriptive (e.g., `NVDA_Company_Snapshot.pdf`, `Tencent_Company_Snapshot.pdf`)

---

## What We're Evaluating

| Area | What we're looking for |
|------|----------------------|
| **AI API integration** | Effective prompt design that returns structured, accurate data. Handling of model responses — parsing, validation, error handling. |
| **Layout execution** | Does the output follow the specified layout — Employees & Customers top-left, Revenue Composition bottom-right? Is it balanced and professional? |
| **Logo pipeline** | Can the tool dynamically identify customers, fetch logos, and embed them? How does it handle missing logos? |
| **Chart generation** | Can the tool render a clean pie chart for revenue composition? |
| **Web implementation** | Clean, functional UI with appropriate loading states and error handling. |
| **Code quality** | Separation of concerns (UI → data fetching → document generation). Readable, maintainable code. |

---

## Submission

Please submit:

1. All source code in a zip file or GitHub repo link
2. Sample output files for at least 3 different companies， but it should support any company. 
3. Brief instructions to run the app locally (dependencies, env vars, startup command)

---

## Reference

The attached `Intel_Snapshot_Reference.pdf` shows the exact layout your output should follow.

Key observations from the reference:
- **Employees & Location** (top-left): centered text showing headcount, founding year, HQ city — clean and minimal
- **Select Customers** (below Employees, still left side): company logos in a grid, each recognizable and well-spaced
- **Revenue Composition** (bottom-right): pie chart with percentage labels on the chart, plus a legend listing each segment name and percentage
- The top-right and bottom-left areas are intentionally empty, creating a balanced diagonal layout

Your output must replicate this spatial arrangement. Styling can differ, but the positioning of sections must match.
