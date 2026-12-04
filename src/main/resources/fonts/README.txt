Bundled fonts for the lowcarbon-campus desktop UI (DESIGN.md typography roles).

Source: Google Fonts repository (https://github.com/google/fonts), ofl/ directory, main branch.
All three families are licensed under the SIL Open Font License 1.1; the license texts are
included next to this file as OFL-poppins.txt, OFL-nunito.txt, OFL-spacemono.txt.

poppins/Poppins-{Regular,Medium,SemiBold,Bold,ExtraBold}.ttf
  https://raw.githubusercontent.com/google/fonts/main/ofl/poppins/Poppins-Regular.ttf (etc.)
nunito/Nunito[wght].ttf  (variable font; no static instances exist in the ofl directory)
  https://raw.githubusercontent.com/google/fonts/main/ofl/nunito/Nunito%5Bwght%5D.ttf
spacemono/SpaceMono-{Regular,Bold,Italic}.ttf
  https://raw.githubusercontent.com/google/fonts/main/ofl/spacemono/SpaceMono-Regular.ttf (etc.)

The fonts are loaded as classpath resources by DesignFonts (getResourceAsStream) and registered
with java.awt.GraphicsEnvironment at startup, so they also work inside the shaded jar.
Chinese glyphs are not present in these Latin fonts; Java's font fallback resolves them to an
installed CJK family (PingFang SC / Hiragino Sans GB / Noto Sans CJK SC / Dialog).
