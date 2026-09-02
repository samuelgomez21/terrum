package com.terrum.concierge.interpreter;

import com.terrum.concierge.model.SearchIntent;

public interface SearchIntentInterpreter {
    SearchIntent interpret(String message);
}
