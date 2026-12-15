package vn.minerua.lumen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class FrameMonitorTest {
    @Test void readySwapchainAloneDoesNotProveInterpolation() {
        var m = new FrameMonitor();
        for (int i=0;i<139;i++) assertNull(m.sample(true,true,i,100+i));
        assertEquals("waiting",m.sample(true,true,139,239));
        for (int i=140;i<200;i++) assertNull(m.sample(true,true,i,100+i));
    }

    @Test void increasingDisplayCounterAndSdkConfirmationRequired() {
        var m = new FrameMonitor();
        assertNull(m.sample(true,false,0,0));
        assertNull(m.sample(true,false,40,80));
        assertNull(m.sample(true,true,41,82));
        assertEquals("confirmed",m.sample(true,true,60,120));
        assertNull(m.sample(true,true,90,180));
    }

    @Test void inactiveAndResetCountersDoNotConfirmOldFrames() {
        var m = new FrameMonitor();
        assertNull(m.sample(false,true,10,20));
        assertNull(m.sample(true,true,50,100));
        assertNull(m.sample(true,true,1,2));
        assertNull(m.sample(true,true,12,24));
        assertEquals("confirmed",m.sample(true,true,26,52));
        m.reset();
        assertNull(m.sample(true,true,50,100));
        assertNull(m.sample(true,true,70,120));
    }

    @Test void statusCanRecoverAfterNoExtraFrames() {
        var m = new FrameMonitor();
        for(int n=0;n<140;n++) m.sample(false,false,0,-1);
        assertNull(m.sample(true,true,10,10));
        assertEquals("confirmed",m.sample(true,true,50,90));
        for(int n=0;n<139;n++) assertNull(m.sample(true,true,51+n,91+n));
        assertEquals("waiting",m.sample(true,true,190,230));
        assertEquals("confirmed",m.sample(true,true,210,270));
    }
}
