"""Emit typed quartets. Calc prints the value of the final assignment."""
from quartet_studio import Program, Type


def generate(tree):
    program = Program()
    variables = {}

    def evaluate(node, line):
        text = node["label"]
        if text == "+":
            left, right = node["children"]
            a, b = evaluate(left, line), evaluate(right, line)
            result = program.temp(Type.INT)
            program.add(a, b, result, line=line)
            return result
        return int(text.lstrip("0") or "0") if text.isdigit() else variables[text]

    for statement in tree["children"]:
        target, expression = statement["children"]
        name, line = target["label"], target["line"]
        program.statement()
        if name not in variables:
            variables[name] = program.variable(name, Type.INT)
        program.assign(evaluate(expression, line), variables[name], line=line)

    program.print(variables[name], line=line)
    return program
