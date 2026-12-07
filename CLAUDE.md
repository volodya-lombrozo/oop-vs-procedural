# Paper

We submit the paper in `paper/` to [ECOOP 2027](https://2027.ecoop.org/track/ecoop-2027-technical-papers).
Round 2 submissions are due on 11 February 2027 (AoE).

Keep the paper in the LIPIcs format with the `lipics-v2021` class vendored in `paper/`.
Fit the camera-ready version into 25 pages, not counting references.
Keep reviewing double-blind: hold the `anonymous` class option,
  cite our own work in the third person,
  and add no links that reveal the authors.

Keep each section of the paper in its own file in `paper/tex/`,
  and let `main.tex` read them with `\input`.

Never type numbers or tables from the experiments into the paper.
`make` generates each of them as a file in `paper/tmp/`,
  and the paper reads it with `\input`.

# Data

Keep every file that a script or `make` generates out of Git,
  listing it in `.gitignore`.
