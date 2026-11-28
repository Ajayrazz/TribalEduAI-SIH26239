import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { StatusChip } from "../status-chip";

describe("StatusChip", () => {
  it("conveys status with visible text, not colour alone", () => {
    render(<StatusChip status="DOWN" label="Not reachable" />);
    const chip = screen.getByText("Not reachable");
    expect(chip.getAttribute("data-status")).toBe("DOWN");
    expect(chip.querySelector("svg")?.getAttribute("aria-hidden")).toBe("true");
  });

  it("falls back to a neutral tone for unknown statuses", () => {
    render(<StatusChip status="SOMETHING_NEW" label="Something new" />);
    expect(screen.getByText("Something new").className).toContain("text-info");
  });
});
