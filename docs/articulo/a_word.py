"""Turn articulo.md into a Word file that uses the course's IEEE template.

Usage: python3 a_word.py  (writes articulo.docx next to this file)

The template is in "strict" Word format, so every tag here uses its namespaces.
Only the small subset of Markdown that articulo.md uses is understood.
"""

import re
import struct
import sys
import zipfile
from pathlib import Path
from xml.sax.saxutils import escape

HERE = Path(__file__).parent
TEMPLATE = HERE.parents[2] / "IEEE template.docx"
FIGURES = HERE.parent / "figuras"
OUT = HERE / "articulo.docx"

COLUMN_TWIPS = 5040            # one column of the two-column page, 252 pt
COLUMN_EMU = COLUMN_TWIPS * 635
A = "http://purl.oclc.org/ooxml/drawingml/main"
PIC = "http://purl.oclc.org/ooxml/drawingml/picture"
IMAGE_REL = "http://purl.oclc.org/ooxml/officeDocument/relationships/image"

# Figures go right after the paragraph that first mentions them.
FIGURE_FILES = {
    "Fig. 1": ("design/1_energia_y_frecuencia.png",
               "Cada punto es una ventana de 2 s de la campaña de diseño, según su frecuencia dominante "
               "y su potencia. Las líneas negras son los umbrales $p_0$ (horizontal) y $f_0$ (vertical)."),
    "Fig. 2": ("design/2_golpe_del_toque.png",
               "El golpe de los toques (en la mano y en la mesa) frente al de 1500 instantes al azar sin "
               "toques. La línea punteada es el umbral $k = 5{,}8$ (campaña de diseño)."),
    "Fig. 3": ("eval/correlacion.png",
               "Arriba: movimiento alrededor de cada toque (gris) y su mediana (azul). Abajo: curva de "
               "desfase de cada grabación y el percentil 99 de su control (naranja). Campaña de evaluación."),
}


# ---------- inline text ----------

def run(text, italic=False, bold=False, vert=None):
    props = ""
    if bold:
        props += "<w:b/><w:bCs/>"
    if italic:
        props += "<w:i/><w:iCs/>"
    if vert:
        props += f'<w:vertAlign w:val="{vert}"/>'
    props = f"<w:rPr>{props}</w:rPr>" if props else ""
    return f'<w:r>{props}<w:t xml:space="preserve">{escape(text)}</w:t></w:r>'


def inline_math(tex, bold=False):
    """Small LaTeX pieces such as f_s = 198{,}8 as Word runs: letters italic, subscripts lowered."""
    tex = tex.replace("{,}", ",")
    for a, b in [(r"\approx", "≈"), (r"\le", "≤"), (r"\mid", "|"), ("\\Delta ", "Δ"),
                 (r"\bar x", "x\u0304"), ("-", "−")]:
        tex = tex.replace(a, b)
    tex = re.sub(r"\\text\{([^}]*)\}", lambda m: "\x01" + m.group(1) + "\x02", tex)
    tex = re.sub(r"\\sqrt\{(.*)\}", r"√(\1)", tex)
    out, upright, i = [], False, 0
    while i < len(tex):
        c = tex[i]
        if c in "\x01\x02":
            upright = c == "\x01"
            i += 1
            continue
        if c in "_^":
            if tex[i + 1] == "{":
                end = tex.index("}", i)
                piece, i = tex[i + 2:end], end + 1
            else:
                piece, i = tex[i + 1], i + 2
            out.append(run(piece, italic=piece.isalpha(), bold=bold,
                           vert="subscript" if c == "_" else "superscript"))
            continue
        out.append(run(c, italic=c.isascii() and c.isalpha() and not upright, bold=bold))
        i += 1
    return "".join(out)


def inline(text, bold=False, italic=False):
    """**bold**, *italic*, $math$ and `code` inside one paragraph."""
    parts = re.split(r"(\*\*[^*]+\*\*|\*[^*]+\*|\$[^$]+\$|`[^`]+`)", text)
    out = []
    for p in parts:
        if not p:
            continue
        if p.startswith("**"):
            out.append(inline(p[2:-2], bold=True, italic=italic))
        elif p.startswith("*"):
            out.append(inline(p[1:-1], bold=bold, italic=True))
        elif p.startswith("$"):
            out.append(inline_math(p[1:-1], bold=bold))
        elif p.startswith("`"):
            out.append(run(p[1:-1], bold=bold, italic=italic))
        else:
            out.append(run(p, bold=bold, italic=italic))
    return "".join(out)


def para(style, content, extra=""):
    return f'<w:p><w:pPr><w:pStyle w:val="{style}"/>{extra}</w:pPr>{content}</w:p>'


# ---------- display equations (Word math) ----------

def mr(text, plain=False):
    sty = '<m:rPr><m:sty m:val="p"/></m:rPr>' if plain else ""
    return f'<m:r>{sty}<m:t xml:space="preserve">{escape(text)}</m:t></m:r>'


def msub(base, sub):
    return f"<m:sSub><m:e>{base}</m:e><m:sub>{sub}</m:sub></m:sSub>"


def msup(base, sup):
    return f"<m:sSup><m:e>{base}</m:e><m:sup>{sup}</m:sup></m:sSup>"


def mfrac(num, den):
    return f"<m:f><m:num>{num}</m:num><m:den>{den}</m:den></m:f>"


def msum(sub, sup, body):
    hide = "" if sup else '<m:supHide m:val="1"/>'
    return (f'<m:nary><m:naryPr><m:chr m:val="∑"/>{hide}</m:naryPr>'
            f"<m:sub>{sub}</m:sub><m:sup>{sup}</m:sup><m:e>{body}</m:e></m:nary>")


def mparen(body, left="(", right=")"):
    # Plain characters instead of a Word delimiter: some viewers draw those as bars.
    return mr(left, plain=True) + body + mr(right, plain=True)


def mbar(x):
    return f'<m:bar><m:barPr><m:pos m:val="top"/></m:barPr><m:e>{mr(x)}</m:e></m:bar>'


def squared_deviation(axis):
    return msup(mparen(msub(mr(axis), mr("n")) + mr("−") + mbar(axis)), mr("2"))


def equations():
    """The five numbered equations of the theory section, in the order they appear."""
    power = (mr("P=") + mfrac(mr("1"), mr("N")) +
             msum(mr("n=1"), mr("N"), mparen(squared_deviation("x") + mr("+") + squared_deviation("y") +
                                             mr("+") + squared_deviation("z"), "[", "]")))
    dft = (msub(mr("X"), mr("k")) + mr("=") +
           msum(mr("n=0"), mr("N−1"), msub(mr("x"), mr("n")) + msup(mr("e"), mr("−j2πkn/N"))) +
           mr(",   ", plain=True) + msub(mr("f"), mr("k")) + mr("=k") +
           mfrac(msub(mr("f"), mr("s")), mr("N")))
    hit = (mr("golpe=", plain=True) +
           mfrac(mr("pico de ", plain=True) + mr("m") + mr(" en ±100 ms", plain=True),
                 mr("mediana de ", plain=True) + mr("m") + mr(" antes del toque", plain=True)))
    log2 = msub(mr("log", plain=True), mr("2", plain=True))
    entropy = (mr("H") + mparen(mr("T")) + mr("=−") +
               msum(mr("t"), "", mr("p") + mparen(mr("t")) + log2 + mr("p") + mparen(mr("t"))))
    mutual = (mr("I") + mparen(mr("T;A")) + mr("=H") + mparen(mr("T")) + mr("−H") + mparen(mr("T|A")))
    return [power, dft, hit, entropy, mutual]


def equation_para(omml, number):
    return (f'<w:p><w:pPr><w:pStyle w:val="equation"/></w:pPr><w:r><w:tab/></w:r>'
            f"<m:oMath>{omml}</m:oMath>"
            f'<w:r><w:rPr><w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/></w:rPr>'
            f"<w:tab/><w:t>({number})</w:t></w:r></w:p>")


# ---------- tables and figures ----------

def cells(line):
    return [c.strip() for c in line.strip().strip("|").split("|")]


def table(rows):
    header, body = rows[0], rows[2:]
    n = len(header)
    # Long columns get room, but a short header must still fit on one line.
    weight = [max(len(header[i]) + 4, min(40, max(len(re.sub(r"[*$]", "", r[i])) for r in body)))
              for i in range(n)]
    widths = [int(COLUMN_TWIPS * w / sum(weight)) for w in weight]
    border = '<w:{0} w:val="single" w:sz="4" w:space="0" w:color="auto"/>'
    borders = "".join(border.format(b) for b in ["top", "bottom", "insideH"])
    xml = (f'<w:tbl><w:tblPr><w:tblW w:w="{sum(widths)}" w:type="dxa"/><w:jc w:val="center"/>'
           f"<w:tblBorders>{borders}</w:tblBorders><w:tblLayout w:type=\"fixed\"/>"
           '<w:tblCellMar><w:left w:w="57" w:type="dxa"/><w:right w:w="57" w:type="dxa"/></w:tblCellMar>'
           "</w:tblPr><w:tblGrid>" + "".join(f'<w:gridCol w:w="{w}"/>' for w in widths) + "</w:tblGrid>")
    for k, row in enumerate([header] + body):
        style = "tablecolhead" if k == 0 else "tablecopy"
        xml += "<w:tr>" + ("<w:trPr><w:tblHeader/></w:trPr>" if k == 0 else "")
        for w, c in zip(widths, row):
            content = inline(c.replace("\\", "/"))
            xml += (f'<w:tc><w:tcPr><w:tcW w:w="{w}" w:type="dxa"/></w:tcPr>'
                    f'{para(style, content, "<w:jc w:val=\"start\"/>")}</w:tc>')
        xml += "</w:tr>"
    return xml + "</w:tbl>"


def png_size(path):
    with open(path, "rb") as f:
        head = f.read(24)
    return struct.unpack(">II", head[16:24])


def figure(rel_id, number, path, caption):
    w, h = png_size(path)
    cx, cy = COLUMN_EMU, int(COLUMN_EMU * h / w)
    drawing = (
        f'<w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0">'
        f'<wp:extent cx="{cx}" cy="{cy}"/><wp:docPr id="{number}" name="Figura {number}"/>'
        f'<a:graphic xmlns:a="{A}"><a:graphicData uri="{PIC}"><pic:pic xmlns:pic="{PIC}">'
        f'<pic:nvPicPr><pic:cNvPr id="{number}" name="fig{number}.png"/><pic:cNvPicPr/></pic:nvPicPr>'
        f'<pic:blipFill><a:blip r:embed="{rel_id}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>'
        f'<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="{cx}" cy="{cy}"/></a:xfrm>'
        f'<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic>'
        f"</wp:inline></w:drawing></w:r>")
    return (f'<w:p><w:pPr><w:keepNext/><w:spacing w:before="6pt"/><w:jc w:val="center"/></w:pPr>{drawing}</w:p>'
            + para("figurecaption", inline(caption)))


# ---------- the document ----------

def section_break(columns):
    cols = f'<w:cols w:num="{columns}" w:space="18pt"/>' if columns > 1 else '<w:cols w:space="36pt"/>'
    return ('<w:sectPr><w:type w:val="continuous"/><w:pgSz w:w="612pt" w:h="792pt" w:code="1"/>'
            '<w:pgMar w:top="54pt" w:right="44.65pt" w:bottom="72pt" w:left="44.65pt" w:header="36pt" '
            f'w:footer="36pt" w:gutter="0pt"/>{cols}<w:docGrid w:linePitch="360"/></w:sectPr>')


def build(md):
    lines = md.splitlines()
    start = lines.index("## Título")
    stop = lines.index("## Figuras")
    lines = lines[start + 1:stop]

    title, author = [l for l in lines[:4] if l.strip()][:2]
    name, rest = author.split(". ", 1)
    dept, uni, email = [s.strip() for s in rest.replace("Universidad", "|Universidad").replace(
        ". dsovallep", "|dsovallep").split("|")]
    body = [para("papertitle", run(title))]
    author_lines = [name, dept.rstrip("."), uni.replace(", Bogotá", "").rstrip("."), "Bogotá, Colombia", email]
    author_runs = "<w:r><w:br/></w:r>".join(run(t) for t in author_lines)
    body.append(f'<w:p><w:pPr><w:pStyle w:val="Author"/><w:spacing w:after="18pt"/>{section_break(1)}'
                f"</w:pPr>{author_runs}</w:p>")

    figures, rels, eqs = [], [], iter(equations())
    eq_number, i = 0, lines.index(next(l for l in lines if l.startswith("## Resumen")))
    in_refs = False
    while i < len(lines):
        line = lines[i].rstrip()
        i += 1
        if not line:
            continue
        if line.startswith("## "):
            text = re.sub(r" — .*$", "", line[3:])
            if text.startswith("Resumen"):
                while not lines[i].strip():
                    i += 1
                abstract = lines[i]
                i += 1
                body.append(para("Abstract", run("Resumen—", italic=True, bold=True) + inline(abstract, bold=True)))
                continue
            if re.match(r"^[IVX]+\. ", text):
                body.append(para("Heading1", run(re.sub(r"^[IVX]+\. ", "", text))))
            else:
                in_refs = text == "Referencias"
                body.append(para("Heading5", run(text)))
            continue
        if line.startswith("Palabras clave:"):
            body.append(para("Keywords", run("Palabras clave—", italic=True, bold=True) +
                             inline(line.split(":", 1)[1].strip(), bold=True)))
            continue
        if line.startswith("### "):
            body.append(para("Heading2", run(re.sub(r"^[A-Z]\. ", "", line[4:]))))
            continue
        if line.startswith("$$"):
            eq_number += 1
            body.append(equation_para(next(eqs), eq_number))
            continue
        m = re.match(r"^\*\*Tabla [IVX]+\. (.*)\*\*$", line)
        if m:
            body.append(para("tablehead", run(m.group(1))))
            rows = []
            while i < len(lines) and not lines[i].strip():
                i += 1
            while i < len(lines) and lines[i].startswith("|"):
                rows.append(cells(lines[i]))
                i += 1
            body.append(table(rows))
            body.append('<w:p><w:pPr><w:spacing w:after="0pt"/></w:pPr></w:p>')
            continue
        if line.startswith("|"):
            rows = []
            i -= 1
            while i < len(lines) and lines[i].startswith("|"):
                rows.append(cells(lines[i]))
                i += 1
            body.append(table(rows))
            body.append('<w:p><w:pPr><w:spacing w:after="0pt"/></w:pPr></w:p>')
            continue
        if line.startswith("- "):
            body.append(para("bulletlist", inline(line[2:])))
            continue
        if in_refs:
            body.append(para("references", inline(line),
                             '<w:numPr><w:ilvl w:val="0"/><w:numId w:val="0"/></w:numPr>'
                             '<w:ind w:start="14.40pt" w:hanging="14.40pt"/>'))
            continue
        number = re.match(r"^(\d+)\. (.*)$", line)
        if number:
            body.append(para("BodyText", run(number.group(1) + ") ") + inline(number.group(2))))
            continue
        body.append(para("BodyText", inline(line)))
        for label, (file, caption) in FIGURE_FILES.items():
            if label in line and label not in figures:
                figures.append(label)
                rels.append(file)
                body.append(figure(f"rIdFig{len(rels)}", len(rels), FIGURES / file, caption))
    if len(figures) != len(FIGURE_FILES):
        sys.exit(f"figures never mentioned: {set(FIGURE_FILES) - set(figures)}")
    body.append(section_break(2))
    return "".join(body), rels


def main():
    md = (HERE / "articulo.md").read_text()
    body, rels = build(md)
    with zipfile.ZipFile(TEMPLATE) as src:
        files = {n: src.read(n) for n in src.namelist() if not n.endswith("/")}

    doc = files["word/document.xml"].decode()
    doc = doc[:doc.index("<w:body>")] + "<w:body>" + body + "</w:body></w:document>"
    files["word/document.xml"] = doc.encode()

    rel_xml = files["word/_rels/document.xml.rels"].decode()
    extra = "".join(f'<Relationship Id="rIdFig{k}" Type="{IMAGE_REL}" Target="media/fig{k}.png"/>'
                    for k in range(1, len(rels) + 1))
    files["word/_rels/document.xml.rels"] = rel_xml.replace("</Relationships>", extra + "</Relationships>").encode()
    for k, file in enumerate(rels, 1):
        files[f"word/media/fig{k}.png"] = (FIGURES / file).read_bytes()

    types = files["[Content_Types].xml"].decode()
    if 'Extension="png"' not in types:
        types = types.replace("<Default Extension=\"xml\"",
                              '<Default Extension="png" ContentType="image/png"/><Default Extension="xml"')
    files["[Content_Types].xml"] = types.encode()

    numbering = files["word/numbering.xml"].decode().replace("TABLE %1. ", "TABLA %1. ")
    files["word/numbering.xml"] = numbering.encode()
    styles = files["word/styles.xml"].decode().replace('w:val="en-US" w:eastAsia="en-US"',
                                                       'w:val="es-CO" w:eastAsia="es-CO"')
    files["word/styles.xml"] = styles.encode()

    with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED) as out:
        for name, data in files.items():
            out.writestr(name, data)
    to_transitional(OUT)
    print(f"wrote {OUT}")


def to_transitional(path):
    """The template is 'strict' Word XML, which Google Docs cannot open.
    Re-save it with LibreOffice as normal (transitional) Word XML, which
    Word and Google Docs both open."""
    import shutil
    import subprocess
    import tempfile
    with tempfile.TemporaryDirectory() as tmp:
        subprocess.run(["soffice", "--headless", "--convert-to", "docx:MS Word 2007 XML",
                        "--outdir", tmp, str(path)], check=True, capture_output=True)
        shutil.move(Path(tmp) / Path(path).name, path)


if __name__ == "__main__":
    main()
