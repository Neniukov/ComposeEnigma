# The Next Door

An interactive job-search story with an explicit **Open to work** status, an Android / Kotlin / Jetpack Compose profile and a **Looking for my next team** headline. The studios and roles are fictional; no application is sent to a real employer.

- Drag across the street to guide the traveller, bend the holographic field and move the orbital intelligence’s gaze.
- Touch a facade to explore a company and its vacancy, or select one of the three numbered buttons. The traveller walks to the selected studio. Each facade keeps a three point trail for company explored, role reviewed and application sent; the selected role card spells out its current stage. A counter tracks distinct companies explored during this visit; repeated touches do not inflate it.
- The North Studio role is an Android Developer position. Its role details call out the fit with the profile's Android, Kotlin and Jetpack Compose focus.
- **View role** unrolls the bottom card from a fixed upper edge, like a scroll unfurling downward. Closing rolls it back from the bottom edge upward. A rotating disclosure arrow and soft fade accompany the motion. The panel overlays and dims the city; role overview, stack, tasks, team and fit scroll inside while application controls stay pinned. **Close role**, a tap on the dimmed background or system Back rolls it away. Switching companies resets the disclosure. On short windows the page scrolls normally.
- **Apply to role** launches a demo application as a paper plane. Its arrival lights the studio and opens the door; the traveller walks inside.
- **Explore more roles** restarts exploration and keeps the explored-company count. **Pause** freezes the scene, including an in-flight plane; **Resume** continues it.
- An **Open to work** beacon follows the traveller, reinforcing the job-search theme within the artwork itself.

The scene is procedural Compose Canvas artwork: beveled facades, window interiors, curtains, neon lintels, wet street reflections, a streetlamp, chimney haze and fireflies. The traveller has distance-driven steps, direction changes, a swaying backpack and scarf. A quadratic curve carries the paper plane and its fading trail.

Above the city, a neural sphere has rotating meridians, projected nodes, a luminous eye that follows the touch, three inclined satellite orbits, magnetic ribbons and floating crystal prisms. Signals travel down curved paths to the studios. Facades carry moving scans and lit edges; a perspective grid and orbiting field markers surround the traveller’s matching white shoes. These effects share the scene clock, so Pause freezes the complete composition. `SupermindRenderer.kt` owns the science-fiction drawing layers.

`NextDoorMotion` owns transient scene state. A frame loop runs only while this destination is active, its lifecycle is resumed and playback is enabled. Frame values are read during drawing; the opportunity card only observes the selected studio and chapter. Leaving and reopening starts a fresh story. No assets, network, persistence or new dependencies are required.

The scene uses a centred 1000 × 1000 coordinate space with matching inverse touch mapping. Short windows use a scrollable layout; the illustration keeps its proportions. Numbered studio controls provide an accessible alternative to gestures, and the current role is announced politely.
