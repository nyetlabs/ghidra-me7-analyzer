// Create a function at each hex address so ME7Decomp can decompile it.
// @category ME7
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;

public class ME7CreateFunc extends GhidraScript {
    @Override
    public void run() throws Exception {
        for (String a : getScriptArgs()) {
            Address addr = toAddr(Long.decode(a.startsWith("0x") ? a : "0x" + a));
            Function f = getFunctionAt(addr);
            if (f == null) {
                disassemble(addr);
                f = createFunction(addr, null);
            }
            if (f == null) {
                println("FAILED " + a);
            }
            else {
                println("FUNC " + f.getName() + " @ " + f.getEntryPoint()
                    + " size " + f.getBody().getNumAddresses());
            }
        }
    }
}
