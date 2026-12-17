// Disassemble each hex address and create a function there.
// ME7Decomp already does this for the addresses it decompiles. This script
// only creates the function and prints its name and size. It writes the program.
// me7ghidra run is -readOnly, so a headless run discards the create.
// @category ME7
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.listing.Function;

public class ME7CreateFunc extends GhidraScript {
    @Override
    public void run() throws Exception {
        for (String a : getScriptArgs()) {
            Address addr = toAddr(Long.decode(a.startsWith("0x") || a.startsWith("0X") ? a : "0x" + a));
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
