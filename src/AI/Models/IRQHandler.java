
package AI.Models;

import AI.AIZeroLogic;
import jx.zero.FirstLevelIrqHandler;

/**
 *
 * @author xuyi
 */
public class IRQHandler implements FirstLevelIrqHandler {
        
    private final int irq;

    public IRQHandler(int irq){
        this.irq = irq;
    }

    @Override
    public void interrupt() {
        if (irq < 0 || irq >= AIZeroLogic.handlers.length){
            return;
        }
        //System.out.println(irq);
        for(FirstLevelIrqHandler handler:AIZeroLogic.handlers[irq]){
            if(handler != null)
                handler.interrupt();
        }
    }

    public static boolean first(int irq){
        if (irq < 0 || irq >= AIZeroLogic.handlers.length){
            return false;
        }
        return AIZeroLogic.handlers[irq][1] == null;
    }
    
}
