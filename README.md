# KPGR1 Rasterization

Computer graphics coursework for KPGR1 at the University of Hradec Králové.
The project is developed step by step in Java Swing.

## Implemented features

- Interactive line drawing with a live preview while dragging.
- Pixel-by-pixel line rasterization using Bresenham's algorithm.
- Shift snapping to the nearest horizontal, vertical, or 45-degree diagonal line.
- Interactive polygon construction. Drag a new vertex to preview its connections
  to the first and last vertices, then release the mouse button to confirm it.
- **Scan-line fill** fills the polygon interior row by row between pairs of edge
  intersections.
- **Seed fill** starts at the clicked pixel and expands through its four
  neighbors. It can match the background color or stop at the boundary color.
- **Cohen–Sutherland line clipping** draws only the part of each segment inside
  a rectangular window. Clipping applies to the preview and the confirmed line.
  The application stores the unclipped segment when you release the mouse button.

## Running the application

1. Open the project in IntelliJ IDEA.
2. Set the project SDK and language level to JDK 21. You can also use JDK 23,
   which matches the checked-in IntelliJ settings.
3. Open [`Main.java`](src/Main.java) and run `Main.main()`.

## Drawing modes

The application starts in line mode with clipping enabled. Drag with the left
mouse button to see a blue preview, then release to draw the line in black.
Hold **Shift** while dragging to snap to a horizontal, vertical, or 45-degree
diagonal. To try clipping, drag a line across the gray rectangle from one side
to the other. Only the part inside the rectangle is drawn.

Change the settings in [`DrawingPanel.java`](src/DrawingPanel.java) and run the
application again to try the other modes.

| Setting | Behavior |
| --- | --- |
| `polygonMode` | Set to `true` to add polygon vertices with the left mouse button. Drag to preview a vertex and release to add it. |
| `lineClippingEnabled` | Set to `false` in line mode to draw full segments and hide the clipping window. |
| `scanLineFillEnabled` | Turns automatic polygon filling on or off in polygon mode. |
| `fillMode` | Chooses `BACKGROUND_COLOR` or `BOUNDARY_COLOR` for seed filling. Right-click inside a region to select the seed. To try background-color seed fill inside a polygon, first set `scanLineFillEnabled` to `false`. |

## Planned features

- Clipping against a convex polygon.
- Canvas reset with the **C** key.
