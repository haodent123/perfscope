package org.jeecg.modules.freight.collection;

import java.time.LocalDate;

public interface FreightCollector {
    String getIndexName();
    boolean collect(LocalDate date);
}
