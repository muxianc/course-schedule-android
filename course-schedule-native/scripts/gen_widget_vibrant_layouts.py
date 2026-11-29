"""
从「纸质文具」小组件布局生成「活力撞色」版本：res/layout/<name>.xml -> res/layout/<name>_vibrant.xml

活力撞色布局不要手改，改原布局后在 course-schedule-native 目录下重新运行：
    python scripts/gen_widget_vibrant_layouts.py

替换规则：
- 颜色 @color/widget_X           -> @color/widget_vibrant_X（values(-night)/colors.xml）
- 背景 widget_background_blue    -> widget_background_blue_brutal（运行时还会按设置换成对应颜色）
- 课程行和标签 -> widget_vibrant_*（带墨黑描边 / 硬阴影）
- 衬线标题           -> 得意黑 @font/smiley_sans，并去掉 textStyle="bold"（字体只有一个字重，再加粗会糊）
"""
import re
from pathlib import Path

LAYOUTS = [
    "course_widget", "course_widget_tiny", "course_widget_double", "course_widget_list",
]
VIBRANT_DRAWABLES = [
    "course_row_live", "course_row", "tag_live", "tag_next",
]


def convert(text: str) -> str:
    text = re.sub(r"@color/widget_(\w+)", r"@color/widget_vibrant_\1", text)
    text = text.replace("@drawable/widget_background_blue\"", "@drawable/widget_background_blue_brutal\"")
    for name in VIBRANT_DRAWABLES:
        text = re.sub(r"@drawable/widget_" + name + r"\b", "@drawable/widget_vibrant_" + name, text)

    def text_view(match: re.Match) -> str:
        element = match.group(0)
        if 'android:fontFamily="serif"' not in element:
            return element
        element = element.replace('android:fontFamily="serif"', 'android:fontFamily="@font/smiley_sans"')
        return re.sub(r'\s*android:textStyle="bold"', "", element)

    text = re.sub(r"<TextView[\s\S]*?/>", text_view, text)

    return text


def main() -> None:
    layout_dir = Path(__file__).resolve().parent.parent / "app/src/main/res/layout"
    for name in LAYOUTS:
        source = layout_dir / f"{name}.xml"
        text = source.read_text(encoding="utf-8")
        out = convert(text)
        out = out.replace("<?xml version=\"1.0\" encoding=\"utf-8\"?>",
                          "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                          f"<!-- 自动生成，请勿手改：由 {name}.xml 经 scripts/gen_widget_vibrant_layouts.py 转成活力撞色 -->", 1)
        (layout_dir / f"{name}_vibrant.xml").write_text(out, encoding="utf-8", newline="\n")
        print(f"{name}.xml -> {name}_vibrant.xml")


if __name__ == "__main__":
    main()
