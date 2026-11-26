# KPGR1 Rasterization

Computer graphics coursework for KPGR1 at the University of Hradec Králové.
The project is developed step by step in Java Swing.

## Implemented features

- Interactive line drawing with a live preview while dragging.
- Pixel-by-pixel line rasterization using Bresenham's algorithm.
- Shift snapping to the nearest horizontal, vertical, or 45-degree diagonal line.
- Interactive polygon construction. Drag a new vertex to preview its connections
  to the first and last vertices, then release the mouse button to confirm it.

## Running the application

1. Open the project in IntelliJ IDEA.
2. Select JDK 21 as the project SDK.
3. Open `src/Main.java` and run `Main.main()`.

## Drawing modes

Set `polygonMode` in `src/DrawingPanel.java` and restart the application.

- `true`: Add polygon vertices with the left mouse button. The first click adds a
  point, the second creates an edge, and the third closes the polygon.
- `false`: Draw individual line segments by dragging with the left mouse button.
  Hold Shift to constrain the direction.

## Planned features

- Seed fill and scan-line polygon fill.
- Cohen–Sutherland line clipping and clipping against a convex polygon.
- Canvas reset with the C key.