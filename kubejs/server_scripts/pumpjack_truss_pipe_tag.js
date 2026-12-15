// Issue #274: encasing a pumpjack's pipe with a Bits n' Bobs Metal Truss made the pumpjack hole report "missing pipe".
//
// Create Diesel Generators walks the blocks below a pumpjack hole and only keeps going through Create's own
// PipeBlock / EncasedPipeBlock / GlassFluidPipeBlock (vertical), its concrete-encased pipe, or any block in the
// createdieselgenerators:pumpjack_pipe tag. Bits n' Bobs' truss pipe is an AxisPipeBlock (a RotatedPillarBlock, not
// one of those classes) and the tag only lists tfmg:industrial_pipe, so the walk stops at the truss and the hole loses
// its pipe. The truss pipe still carries fluid straight through, so list it in the tag.
ServerEvents.tags("block", event => {
    event.add("createdieselgenerators:pumpjack_pipe", "bits_n_bobs:industrial_truss_pipe")
})
