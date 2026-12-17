// Decompile a slice of a function: arguments are entry and end, inclusive.
// Removes the function that contains entry, decompiles a temporary body over
// that range, then creates a function again at the old entry. The previous
// name, plate comment, and body extent are not restored. me7ghidra run is
// -readOnly, so a headless run discards these writes.
// @category ME7
import ghidra.app.decompiler.DecompInterface;
import ghidra.app.decompiler.DecompileResults;
import ghidra.app.script.GhidraScript;
import ghidra.program.model.address.Address;
import ghidra.program.model.address.AddressSet;
import ghidra.program.model.listing.Function;
import ghidra.program.model.symbol.SourceType;

public class ME7DecompCut extends GhidraScript {
    private Address addr(String a) {
        return toAddr(Long.decode(a.startsWith("0x") || a.startsWith("0X") ? a : "0x" + a));
    }

    @Override
    public void run() throws Exception {
        String[] args = getScriptArgs();
        if (args.length < 2) {
            println("usage: ME7DecompCut.java <entry> <end>");
            return;
        }
        Address entry = addr(args[0]);
        Address end = addr(args[1]);
        Function full = getFunctionContaining(entry);
        Address fullStart = full == null ? null : full.getEntryPoint();
        Function part = null;
        DecompInterface di = new DecompInterface();
        try {
            if (full != null) {
                removeFunction(full);
            }
            AddressSet body = new AddressSet(entry, end);
            part = currentProgram.getFunctionManager().createFunction(
                "FUN_" + entry, entry, body, SourceType.USER_DEFINED);
            di.openProgram(currentProgram);
            println("==================== " + entry + "-" + end + " body " + part.getBody().getMinAddress() + "-" + part.getBody().getMaxAddress());
            DecompileResults res = di.decompileFunction(part, 120, monitor);
            println(res.decompileCompleted() ? res.getDecompiledFunction().getC() : "decompile failed: " + res.getErrorMessage());
        }
        finally {
            di.dispose();
            if (part != null) {
                removeFunction(part);
            }
            if (fullStart != null) {
                disassemble(fullStart);
                createFunction(fullStart, null);
            }
        }
    }
}
