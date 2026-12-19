"""A name becomes available after its first assignment. All values are integers."""


def check(tree, report):
    names = set()

    def error(node, message):
        report.error("semantic", message, line=node["line"], column=node["col_start"],
                     length=node["col_end"] - node["col_start"])

    def check_expression(node):
        text = node["label"]
        if text == "+":
            for child in node["children"]:
                check_expression(child)
        elif text.isdigit():
            digits = text.lstrip("0") or "0"
            if len(digits) > 10 or int(digits) > 2**31 - 1:
                error(node, "Integer literal exceeds 32 bits")
        elif text not in names:
            error(node, f"Use of {text!r} before assignment")

    for statement in tree["children"]:
        target, expression = statement["children"]
        check_expression(expression)
        name = target["label"]
        if name in {"_", "true", "false", "NaN", "Infinity"}:
            error(target, f"Reserved name {name!r}")
        elif name not in names:
            names.add(name)
            report.symbol(name, "int")
