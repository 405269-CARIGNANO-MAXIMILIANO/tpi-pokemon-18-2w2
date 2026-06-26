/**
 * Inline fallback shown when a card has no image or its image fails to load.
 * A self-contained SVG data-URI so no static asset file is required.
 */
export const CARD_PLACEHOLDER =
  "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' width='80' height='112'>" +
  "<rect width='80' height='112' rx='8' fill='%232e2e33'/>" +
  "<text x='40' y='62' fill='white' font-size='9' text-anchor='middle' font-family='monospace'>CARD</text></svg>";
