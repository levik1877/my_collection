# Collection tag filter — 2026-12-08

Applied unslop-anything to the public collections list using the approved monochrome direction. All active tags load from GET /tags in the existing external right rail; buttons wrap and retain its header-aligned width. Selection filters collections together with search and sorting. Repeat click or All tags resets selection. Added loading, retry, and empty states. Profile collections remain without the public tag rail.

Verification: six collection tests passed, including unused tags, selection, reset and search combination. Production build passed (existing bundle-size warning). Wiring check preserved all recorded controls. Rendered viewport and zoom checks not performed. No performance claim.
