//package com.xdp.so.observer.handler;
//
//import com.xdp.so.observer.disruptor.AbstractEventHandler;
//import com.xdp.so.observer.event.MetricSummaryEvent;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Component;
//
//@Slf4j
//@Component
//public class MetricSummaryEventHandler extends AbstractEventHandler<MetricSummaryEvent> {
//
//
//    @Override
//    protected void processEvent(MetricSummaryEvent event) throws Exception {
//
//    }
//
//    @Override
//    public String getName() {
//        return "summary";
//    }
//
//    @Override
//    public String getEventType() {
//        return "summary";
//    }
//
//    @Override
//    public Class<MetricSummaryEvent> getDataClass() {
//        return MetricSummaryEvent.class;
//    }
//
//}