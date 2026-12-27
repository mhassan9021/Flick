fn main() {
    // application icon (resource id 1 is what the window and taskbar use)
    #[cfg(windows)]
    {
        println!("cargo:rerun-if-changed=assets/flick.rc");
        println!("cargo:rerun-if-changed=assets/flick.ico");
        let _ = embed_resource::compile("assets/flick.rc", embed_resource::NONE);
    }
}
