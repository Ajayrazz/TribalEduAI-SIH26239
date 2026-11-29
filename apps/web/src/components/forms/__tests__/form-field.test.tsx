import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { FormField, describedBy } from "../form-field";

describe("FormField", () => {
  it("names the control exactly by its label and marks required fields with aria-required", () => {
    render(
      <FormField id="pw" label="Password" hint="10+ chars" error="Too short" required>
        <input id="pw" aria-describedby={describedBy("pw", "10+ chars", "Too short")} />
      </FormField>,
    );
    const input = screen.getByLabelText("Password", { exact: true });
    expect(input.getAttribute("aria-required")).toBe("true");
    expect(input.getAttribute("aria-describedby")).toBe("pw-hint pw-error");
    expect(screen.getByRole("alert").textContent).toBe("Too short");
  });
});
