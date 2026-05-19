package com.perfscope.server.parser;

import java.util.ArrayList;
import java.util.List;

public class StaticChecks {

    public void runChecks(CodeStructure structure) {
        if (structure == null || structure.getMethods() == null) {
            return;
        }

        List<String> warnings = new ArrayList<>();

        for (MethodInfo method : structure.getMethods()) {
            String methodRef = method.getName() + " (line " + method.getStartLine() + ")";

            if (method.getLineCount() > 100) {
                warnings.add("HIGH: Method " + methodRef + " exceeds 100 lines (" + method.getLineCount() + ")");
            }

            if (method.getComplexity() > 20) {
                warnings.add("HIGH: Method " + methodRef + " complexity exceeds 20 (" + method.getComplexity() + ")");
            }

            if (method.getParameters() != null && method.getParameters().size() > 7) {
                warnings.add("MEDIUM: Method " + methodRef + " has more than 7 parameters (" + method.getParameters().size() + ")");
            }
        }

        structure.setStaticCheckWarnings(warnings);
    }
}
