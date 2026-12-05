from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from docx import Document
from docx.enum.section import WD_ORIENT
from docx.enum.table import WD_CELL_VERTICAL_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.shared import Inches, Pt, RGBColor
from docx.oxml import OxmlElement
from docx.oxml.ns import qn


ROOT = Path(r"C:\Users\azhar\AndroidStudioProjects\EquipmentLeasing")
OUT = ROOT / "SEED_Secret_Key_Encryption_Lab_Report.docx"
TEMP = Path(r"C:\Users\azhar\AppData\Local\Temp")
SHARED = Path(r"C:\Users\azhar\OneDrive\Desktop\VM_Shared")

IMG = {
    "frequency": SHARED / "Screenshot from 2026-11-09 03-30-52.png",
    "task1_final": TEMP / "codex-clipboard-6c55269d-e3e5-4356-95b9-2907cebfceae.png",
    "task2_aes": TEMP / "codex-clipboard-a27b02c3-3005-4354-949e-b27f119417ed.png",
    "task2_blowfish": TEMP / "codex-clipboard-b256cc31-73fa-4e2c-8b4f-a0361431f996.png",
    "task2_cfb": TEMP / "codex-clipboard-a984ee7d-ecf4-46d3-92fb-ace830e7ada0.png",
    "bmp_original": TEMP / "codex-clipboard-af3a9b8f-0407-4828-b761-708c67c3caf3.png",
    "bmp_ecb": TEMP / "codex-clipboard-ff4f4028-311b-4b63-9820-46f0e95002d4.png",
    "bmp_cbc": TEMP / "codex-clipboard-a52ddacf-381c-4bb1-9aaa-0c39751585f2.png",
    "task4": TEMP / "codex-clipboard-b15c2aa5-afc8-43ed-80b9-0d53ba6eb6c2.png",
    "task5": TEMP / "codex-clipboard-11236dec-abf8-4fec-9ffe-63664ddd6d57.png",
    "task6_iv": TEMP / "codex-clipboard-f40a6edd-d391-4a6e-a82c-43f358fd668c.png",
    "task6_ofb": TEMP / "codex-clipboard-7b7a4af0-8e96-47d1-8639-dc1a3b5303fc.png",
    "task6_oracle": TEMP / "codex-clipboard-a5ffc69c-bcc9-45d9-a970-55c846a2312d.png",
    "task7": TEMP / "codex-clipboard-8f5ddbbc-a363-4a00-90fe-9975e8a14772.png",
}


def set_cell_shading(cell, fill):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = tc_pr.find(qn("w:shd"))
    if shd is None:
        shd = OxmlElement("w:shd")
        tc_pr.append(shd)
    shd.set(qn("w:fill"), fill)


def set_cell_margins(cell, top=100, start=110, bottom=100, end=110):
    tc = cell._tc
    tc_pr = tc.get_or_add_tcPr()
    tc_mar = tc_pr.first_child_found_in("w:tcMar")
    if tc_mar is None:
        tc_mar = OxmlElement("w:tcMar")
        tc_pr.append(tc_mar)
    for m, v in (("top", top), ("start", start), ("bottom", bottom), ("end", end)):
        node = tc_mar.find(qn("w:" + m))
        if node is None:
            node = OxmlElement("w:" + m)
            tc_mar.append(node)
        node.set(qn("w:w"), str(v))
        node.set(qn("w:type"), "dxa")


def set_table_borders(table, color="D9D9D9"):
    tbl_pr = table._tbl.tblPr
    borders = tbl_pr.first_child_found_in("w:tblBorders")
    if borders is None:
        borders = OxmlElement("w:tblBorders")
        tbl_pr.append(borders)
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        tag = "w:" + edge
        element = borders.find(qn(tag))
        if element is None:
            element = OxmlElement(tag)
            borders.append(element)
        element.set(qn("w:val"), "single")
        element.set(qn("w:sz"), "5")
        element.set(qn("w:space"), "0")
        element.set(qn("w:color"), color)


def format_table(table, widths, header=True):
    table.autofit = False
    set_table_borders(table)
    for row_idx, row in enumerate(table.rows):
        row._tr.get_or_add_trPr().append(OxmlElement("w:cantSplit"))
        for col_idx, cell in enumerate(row.cells):
            if col_idx < len(widths):
                cell.width = Inches(widths[col_idx])
            cell.vertical_alignment = WD_CELL_VERTICAL_ALIGNMENT.CENTER
            set_cell_margins(cell)
            if header and row_idx == 0:
                set_cell_shading(cell, "234E70")
                for p in cell.paragraphs:
                    p.paragraph_format.space_after = Pt(0)
                    for run in p.runs:
                        run.bold = True
                        run.font.color.rgb = RGBColor(255, 255, 255)
            elif row_idx % 2 == 0:
                set_cell_shading(cell, "F2F6F9")
            for p in cell.paragraphs:
                p.paragraph_format.space_after = Pt(1)
                p.paragraph_format.line_spacing = 1.05
                for run in p.runs:
                    run.font.name = "Arial"
                    run.font.size = Pt(9)
                    run._element.get_or_add_rPr().rFonts.set(qn("w:ascii"), "Arial")
                    run._element.get_or_add_rPr().rFonts.set(qn("w:hAnsi"), "Arial")


def add_table(doc, headers, rows, widths, font_size=9):
    table = doc.add_table(rows=1, cols=len(headers))
    table.style = "Table Grid"
    for i, value in enumerate(headers):
        table.rows[0].cells[i].text = str(value)
    for row in rows:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            cells[i].text = str(value)
    format_table(table, widths, True)
    for row in table.rows:
        for cell in row.cells:
            for p in cell.paragraphs:
                for run in p.runs:
                    run.font.size = Pt(font_size)
    return table


def set_run_font(run, size=None, bold=None, color="242424", italic=None, name="Arial"):
    run.font.name = name
    run._element.get_or_add_rPr().rFonts.set(qn("w:ascii"), name)
    run._element.get_or_add_rPr().rFonts.set(qn("w:hAnsi"), name)
    run.font.color.rgb = RGBColor.from_string(color)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if italic is not None:
        run.italic = italic


def body(doc, text, after=6):
    p = doc.add_paragraph(style="Normal")
    p.paragraph_format.space_after = Pt(after)
    p.paragraph_format.line_spacing = 1.08
    p.add_run(text)
    return p


def heading(doc, text, level=1):
    p = doc.add_paragraph(text, style=f"Heading {level}")
    p.paragraph_format.keep_with_next = True
    return p


def image_bytes(path, crop=None, max_width=2200):
    im = Image.open(path).convert("RGB")
    if crop:
        im = im.crop(crop)
    if im.width > max_width:
        height = int(im.height * max_width / im.width)
        im = im.resize((max_width, height), Image.Resampling.LANCZOS)
    stream = BytesIO()
    im.save(stream, format="PNG", optimize=True)
    stream.seek(0)
    return stream


def add_figure(doc, path=None, caption="", alt="", crop=None, width=9.5, stream=None):
    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(2)
    p.paragraph_format.space_after = Pt(2)
    source = stream if stream is not None else image_bytes(path, crop)
    inline = p.add_run().add_picture(source, width=Inches(width))
    inline._inline.docPr.set("descr", alt)
    cp = doc.add_paragraph()
    cp.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cp.paragraph_format.space_before = Pt(2)
    cp.paragraph_format.space_after = Pt(6)
    r = cp.add_run(caption)
    set_run_font(r, size=8.5, color="5B6570", italic=True)


def bitmap_triptych():
    originals = [
        (IMG["bmp_original"], (480, 300, 960, 465), "Original"),
        (IMG["bmp_ecb"], (614, 370, 1092, 530), "ECB"),
        (IMG["bmp_cbc"], (612, 370, 1090, 530), "CBC"),
    ]
    panel_w, panel_h, label_h, gap = 640, 210, 52, 16
    canvas = Image.new("RGB", (3 * panel_w + 4 * gap, panel_h + label_h + 2 * gap), "white")
    draw = ImageDraw.Draw(canvas)
    try:
        font = ImageFont.truetype("arial.ttf", 30)
    except OSError:
        font = ImageFont.load_default()
    for idx, (path, box, label) in enumerate(originals):
        im = Image.open(path).convert("RGB").crop(box)
        im = im.resize((panel_w, panel_h), Image.Resampling.LANCZOS)
        x = gap + idx * (panel_w + gap)
        draw.text((x, gap), label, fill="#202020", font=font)
        canvas.paste(im, (x, label_h + gap))
        draw.rectangle((x, label_h + gap, x + panel_w - 1, label_h + gap + panel_h - 1), outline="#C8D0D8", width=2)
    stream = BytesIO()
    canvas.save(stream, format="PNG", optimize=True)
    stream.seek(0)
    return stream


doc = Document()
sec = doc.sections[0]
sec.orientation = WD_ORIENT.LANDSCAPE
sec.page_width = Inches(11)
sec.page_height = Inches(8.5)
sec.top_margin = Inches(0.48)
sec.bottom_margin = Inches(0.48)
sec.left_margin = Inches(0.62)
sec.right_margin = Inches(0.62)

styles = doc.styles
normal = styles["Normal"]
normal.font.name = "Arial"
normal._element.rPr.rFonts.set(qn("w:ascii"), "Arial")
normal._element.rPr.rFonts.set(qn("w:hAnsi"), "Arial")
normal.font.size = Pt(10)
normal.font.color.rgb = RGBColor(36, 36, 36)
normal.paragraph_format.space_after = Pt(5)
normal.paragraph_format.line_spacing = 1.08

title_style = styles["Title"]
title_style.font.name = "Arial"
title_style._element.rPr.rFonts.set(qn("w:ascii"), "Arial")
title_style._element.rPr.rFonts.set(qn("w:hAnsi"), "Arial")
title_style.font.size = Pt(26)
title_style.font.bold = True
title_style.font.color.rgb = RGBColor(0, 0, 0)
title_style.paragraph_format.space_after = Pt(5)

subtitle_style = styles["Subtitle"]
subtitle_style.font.name = "Arial"
subtitle_style._element.rPr.rFonts.set(qn("w:ascii"), "Arial")
subtitle_style._element.rPr.rFonts.set(qn("w:hAnsi"), "Arial")
subtitle_style.font.size = Pt(12)
subtitle_style.font.color.rgb = RGBColor(0, 0, 0)
subtitle_style.paragraph_format.space_after = Pt(12)

for stylename, size in (("Heading 1", 17), ("Heading 2", 12)):
    s = styles[stylename]
    s.font.name = "Arial"
    s._element.rPr.rFonts.set(qn("w:ascii"), "Arial")
    s._element.rPr.rFonts.set(qn("w:hAnsi"), "Arial")
    s.font.size = Pt(size)
    s.font.bold = True
    s.font.color.rgb = RGBColor(0, 0, 0)
    s.paragraph_format.space_before = Pt(8)
    s.paragraph_format.space_after = Pt(5)


# Cover and executive summary
p = doc.add_paragraph("SEED Secret Key Encryption Lab Report", style="Title")
p.paragraph_format.keep_with_next = True
doc.add_paragraph("Practical work in the Ubuntu 20.04 virtual machine", style="Subtitle")
body(doc, "Date: 9 November 2026", after=8)
body(
    doc,
    "This report records my work on the SEED secret-key encryption lab. I used frequency analysis, OpenSSL, the lab's Docker encryption oracle, and a C program built with the OpenSSL EVP library. The experiments show how ciphertext modes affect visible structure, padding, error recovery, and the consequences of IV reuse or predictability.",
    after=9,
)
heading(doc, "Summary of results", 1)
add_table(
    doc,
    ["Task", "Experiment", "Observed result"],
    [
        ["1", "Frequency analysis", "Recovered the monoalphabetic substitution mapping and readable article text."],
        ["2", "Cipher and mode options", "AES-CBC, Blowfish-CBC, and AES-CFB round trips recovered the sample message."],
        ["3", "ECB and CBC images", "ECB retained some image structure; CBC looked like pixel noise."],
        ["4", "Padding", "CBC and ECB padded to full blocks; CFB and OFB preserved the 5-byte length."],
        ["5", "Ciphertext bit error", "Observed distinct damage patterns for ECB, CBC, CFB, and OFB."],
        ["6", "IV experiments", "Repeated IVs exposed ciphertext relationships; the predictable-IV oracle revealed its secret."],
        ["7", "EVP dictionary search", "The key word was Syracuse, padded to Syracuse########."],
    ],
    [0.6, 2.35, 6.55],
    9,
)
body(doc, "The results below include the commands' outputs, the interpretation of each observation, and selected screenshots from the VM.", after=0)


# Task 1 frequency analysis
doc.add_page_break()
heading(doc, "Task 1 Frequency Analysis", 1)
body(
    doc,
    "I ran the supplied frequency script on ciphertext.txt. The most common letters were n (488), y (373), v (348), x (291), and u (280). The leading trigrams were ytn (78), vup (30), and mur (20). Because a monoalphabetic substitution preserves repeated patterns, I tested ytn as THE and then checked the mapping against repeated words and the rest of the text.",
)
body(
    doc,
    "The frequency counts guided the first guesses, but I kept a mapping only when it made several surrounding words consistent. For example, ytn mapped to THE, vup to AND, and xb to OF. The complete substitution is recorded in the next section.",
)
add_figure(
    doc,
    path=IMG["frequency"],
    caption="Figure 1. Frequency output from freq.py, including single-letter, bigram, and trigram counts.",
    alt="Ubuntu terminal displaying the output of freq.py and the top single-letter frequencies.",
    width=9.5,
)


# Task 1 solution and evidence
doc.add_page_break()
heading(doc, "Task 1 Recovered Substitution", 1)
body(
    doc,
    "After testing repeated words and refining the guesses, I applied the complete ciphertext-to-plaintext mapping. The cipher alphabet and its corresponding plaintext alphabet were:",
)
add_table(
    doc,
    ["Ciphertext letters", "Plaintext letters"],
    [
        ["ytnvupxbmqihrazdlcgesfokjw", "THEANDOFISLRGCUYWMBPKVJXQZ"],
    ],
    [4.7, 4.7],
    10,
)
body(
    doc,
    "The decoded text became coherent and referred to the Oscars and the 2018 awards season. The lab preprocessing removed punctuation and numbers while retaining spaces, which explains why the number in the opening sentence does not appear in the decoded text. The term Bagger belongs to the source article's wording and was not a failed substitution.",
)
add_figure(
    doc,
    path=IMG["task1_final"],
    crop=(72, 362, 1100, 410),
    caption="Figure 2. The final substitution command and the first two decoded output lines. The source article is linked in References.",
    alt="Terminal showing the final tr substitution command and two readable decoded lines.",
    width=9.5,
)


# Task 2 AES CBC
doc.add_page_break()
heading(doc, "Task 2 Cipher and Mode Options", 1)
heading(doc, "AES 128 CBC", 2)
body(
    doc,
    "I created the sample text Secret-key encryption lab followed by a newline. Its length was 26 bytes. I encrypted it with AES-128-CBC using the fixed lab key 00112233445566778889aabbccddeeff and IV 0102030405060708090a0b0c0d0e0f10, then decrypted it with the same values. The recovered text matched the original.",
)
body(
    doc,
    "The ciphertext occupied 32 bytes. AES-CBC operates on 16-byte blocks, so OpenSSL added padding to complete the final block. The xxd output showed hexadecimal ciphertext bytes rather than readable plaintext.",
)
add_figure(
    doc,
    path=IMG["task2_aes"],
    caption="Figure 3. AES-128-CBC round trip and hexadecimal view of the ciphertext.",
    alt="Terminal showing AES-128-CBC encryption and decryption commands, recovered message, and xxd ciphertext bytes.",
    width=9.5,
)


# Task 2 Blowfish and CFB
doc.add_page_break()
heading(doc, "Task 2 Additional Cipher Options", 1)
body(
    doc,
    "I repeated the round trip with Blowfish-CBC, using its 8-byte IV, and AES-128-CFB, using a 16-byte IV. Both decryptions returned the original sample text. The CFB ciphertext was 26 bytes, matching the plaintext length; the Blowfish-CBC ciphertext was padded to a full Blowfish block.",
)
add_figure(
    doc,
    path=IMG["task2_blowfish"],
    crop=(70, 220, 1355, 490),
    caption="Figure 4. Blowfish-CBC encryption and decryption recovered the sample text.",
    alt="Terminal showing Blowfish-CBC commands and the recovered sample text.",
    width=9.5,
)
add_figure(
    doc,
    path=IMG["task2_cfb"],
    crop=(70, 315, 1355, 660),
    caption="Figure 5. AES-128-CFB round trip and byte counts showing ciphertext length equal to plaintext length.",
    alt="Terminal showing AES-128-CFB commands and a wc output of 26 bytes for both plaintext and ciphertext.",
    width=9.5,
)


# Task 3 image comparison
doc.add_page_break()
heading(doc, "Task 3 ECB and CBC Image Comparison", 1)
body(
    doc,
    "I encrypted the supplied bitmap with AES-128 in ECB and CBC modes, then restored the original 54-byte bitmap header so the viewer could display the encrypted image data. In the supplied red-oval and blue-rectangle picture, ECB left the shapes recognizable even though the colors shifted and the image looked pixelated. CBC looked like random pixel noise.",
)
body(
    doc,
    "I repeated the comparison with a screenshot converted from PNG to BMP. I observed a slightly blurry, dotted appearance with ECB and a much more completely blurred, dotted appearance with CBC. ECB encrypts identical blocks independently, so repeated image patterns can remain visible. CBC chains each block to the previous ciphertext block, obscuring those patterns.",
)
add_figure(
    doc,
    caption="Figure 6. Side-by-side crops from the VM image viewer: original bitmap, ECB output, and CBC output.",
    alt="Three-panel comparison of the original red oval and blue rectangle, the patterned ECB image, and the noise-like CBC image.",
    stream=bitmap_triptych(),
    width=9.5,
)


# Task 4 padding
doc.add_page_break()
heading(doc, "Task 4 Padding", 1)
body(
    doc,
    "I encrypted 5-byte, 10-byte, and 16-byte files with AES-128-CBC. AES has a 16-byte block size. OpenSSL used PKCS-style padding, including a full padding block when the plaintext already occupied exactly one block.",
)
add_table(
    doc,
    ["Plaintext length", "Ciphertext length", "Padding bytes observed after no-padding decryption"],
    [
        ["5 bytes", "16 bytes", "0b repeated 11 times"],
        ["10 bytes", "16 bytes", "06 repeated 6 times"],
        ["16 bytes", "32 bytes", "10 repeated 16 times"],
    ],
    [1.55, 1.6, 6.25],
    9,
)
body(
    doc,
    "The final byte value is repeated across the padding area and equals the number of padding bytes. ECB and CBC require block padding in this experiment. CFB and OFB process data as streams, so their 5-byte ciphertexts remained 5 bytes.",
)
add_figure(
    doc,
    path=IMG["task4"],
    crop=(70, 75, 1355, 690),
    caption="Figure 7. No-padding decryption exposes the padding bytes, and the mode comparison shows the resulting file sizes.",
    alt="Terminal showing 0b, 06, and 10 padding bytes plus ciphertext sizes for ECB, CBC, CFB, and OFB.",
    width=9.5,
)


# Task 5 propagation
doc.add_page_break()
heading(doc, "Task 5 Error Propagation", 1)
body(
    doc,
    "I encrypted a 1,024-byte file of repeated A characters, flipped one bit in ciphertext byte 55, and decrypted each corrupted copy. Byte 55 is in AES block 4, which covers bytes 49 through 64. Before the experiment, I predicted how each mode would propagate the error; the observed byte differences matched those predictions.",
)
add_table(
    doc,
    ["Mode", "Prediction", "Observed differing plaintext bytes"],
    [
        ["ECB", "The affected 16-byte block becomes unreadable.", "49-64 (16 bytes)"],
        ["CBC", "The affected block is corrupted; the matching bit flips in the next block.", "49-64 plus byte 71 (17 bytes)"],
        ["CFB", "The corresponding bit flips in the affected block; the following block is corrupted.", "Byte 55 plus bytes 65-80 (17 bytes)"],
        ["OFB", "Only the corresponding plaintext bit changes.", "Byte 55 (1 byte)"],
    ],
    [0.9, 4.1, 4.4],
    8.5,
)
body(
    doc,
    "ECB damaged only its corresponding plaintext block. CBC made that block unreadable and flipped the matching bit in the following block. With OpenSSL's full-block AES-CFB mode, the changed bit affected byte 55 and feedback corrupted the next block; decryption then recovered. OFB used the same keystream independently of ciphertext, so only the corresponding bit changed.",
)
add_figure(
    doc,
    path=IMG["task5"],
    crop=(70, 100, 1355, 450),
    caption="Figure 8. Byte-by-byte comparison of each recovered file against the original plaintext.",
    alt="Terminal output listing the changed byte counts and positions for ECB, CBC, CFB, and OFB.",
    width=9.5,
)


# Task 6.1
doc.add_page_break()
heading(doc, "Task 6 Initial Vectors", 1)
heading(doc, "Task 6.1 IV Reuse", 2)
body(
    doc,
    "I encrypted the same message with the same AES-128-CBC key. Changing the IV changed the ciphertext; repeating the original IV produced identical ciphertext. This demonstrates why an IV must not be reused with the same key in CBC mode. The IV is transmitted with the ciphertext, but it still needs to be unique.",
)
add_figure(
    doc,
    path=IMG["task6_iv"],
    crop=(70, 100, 1355, 510),
    caption="Figure 9. The comparison reports different ciphertext for different IVs and identical ciphertext when the IV is reused.",
    alt="Terminal showing CBC encryption with two different IVs and a repeated IV, followed by True comparison results.",
    width=9.5,
)


# Task 6.2
doc.add_page_break()
heading(doc, "Task 6.2 Known Plaintext with OFB", 1)
body(
    doc,
    "The supplied known plaintext and two ciphertexts were encrypted with OFB using a reused IV. OFB generates a keystream from the key and IV, then XORs that stream with the plaintext. Reusing both key and IV reuses the keystream, so I recovered the second plaintext with P2 = P1 XOR C1 XOR C2.",
)
body(
    doc,
    "The calculation returned the lab's hidden message. For CFB with a repeated IV, the same reasoning reveals the first AES block (16 bytes); subsequent keystream depends on ciphertext feedback and generally differs.",
)
add_figure(
    doc,
    path=IMG["task6_ofb"],
    crop=(70, 100, 1355, 285),
    caption="Figure 10. XORing the known plaintext with the two ciphertexts recovers the second plaintext.",
    alt="Terminal showing the XOR calculation and the recovered 24-byte message.",
    width=9.5,
)


# Task 6.3
doc.add_page_break()
heading(doc, "Task 6.3 Predictable IV Oracle", 1)
body(
    doc,
    "I started the lab's local Docker oracle. It encrypted a secret under AES-CBC and displayed the IV used for the secret plus the predictable next IV. I submitted a chosen 16-byte block designed so that, if the secret candidate were correct, the first ciphertext block would match the secret ciphertext.",
)
body(
    doc,
    "An initial candidate calculation omitted an IV byte that differed, so those probes were inconclusive. After recomputing the XOR across all 16 IV bytes, the first block of the chosen-plaintext ciphertext matched the secret ciphertext exactly. The secret was therefore Yes. The match demonstrates that a predictable CBC IV can enable a chosen-plaintext test even when the AES key remains unknown.",
)
add_figure(
    doc,
    path=IMG["task6_oracle"],
    crop=(70, 100, 1355, 680),
    caption="Figure 11. The corrected chosen plaintext produces a first ciphertext block matching Bob's secret ciphertext.",
    alt="Oracle terminal output showing the initial secret ciphertext, changing next IVs, and the corrected query whose ciphertext begins with the secret block.",
    width=9.5,
)


# Task 7
doc.add_page_break()
heading(doc, "Task 7 Programming with the EVP Library", 1)
body(
    doc,
    "I wrote a C program that reads words from words.txt, skips words of 16 bytes or longer, appends # characters to make each candidate key 16 bytes, and encrypts the supplied plaintext with AES-128-CBC through OpenSSL EVP. The program compares each 32-byte result with the supplied ciphertext.",
)
body(
    doc,
    "The matching word was Syracuse. Padding it to 16 bytes produced the key Syracuse########. The successful comparison confirmed the key for the given plaintext, ciphertext, and IV.",
)
add_figure(
    doc,
    path=IMG["task7"],
    crop=(70, 95, 1355, 690),
    caption="Figure 12. The EVP dictionary search found Syracuse and printed the padded AES key.",
    alt="Terminal showing the final C code, gcc link command, successful run, and Syracuse padded with eight number signs.",
    width=9.5,
)


# Conclusion and references
doc.add_page_break()
heading(doc, "Conclusion", 1)
body(
    doc,
    "The experiments showed that encryption strength depends on correct mode and IV use as well as on the cipher. ECB exposed repeated image structure. CBC and ECB padding produced block-aligned ciphertext, while CFB and OFB handled short inputs without padding. A single ciphertext-bit error produced mode-specific damage, and reusing or predicting an IV exposed relationships that should remain hidden. The EVP program also demonstrated how a known plaintext and ciphertext can validate candidate keys.",
)
heading(doc, "References", 1)
p = body(doc, "[1] SEED Labs, Secret-Key Encryption Lab, lab handout and supplied files.", after=2)
p2 = doc.add_paragraph()
p2.paragraph_format.space_after = Pt(8)
r = p2.add_run("https://seedsecuritylabs.org/Labs_20.04/Files/Crypto_Encryption/Crypto_Encryption.pdf")
set_run_font(r, size=9, color="234E70")
heading(doc, "Source text check", 2)
body(
    doc,
    "The brief decoded excerpt in Figure 2 was checked against a 2018 Oscars article by Cara Buckley. This reference helped interpret the article-specific term Bagger; the report otherwise summarizes the decoded content.",
    after=3,
)
p3 = doc.add_paragraph()
p3.paragraph_format.space_after = Pt(0)
r = p3.add_run("WRAL article by Cara Buckley, published 1 March 2018: ")
set_run_font(r, size=9)
r = p3.add_run("https://www.wral.com/archive/17385124/")
set_run_font(r, size=9, color="234E70")


doc.save(OUT)
print(OUT)
