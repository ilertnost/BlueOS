#!/usr/bin/env python3
"""Stage and verify the approved Blue-chan voice assets for the shared Android library.

Usage: python3 tools/prepare_bluechan_voice.py APPROVED_STAGE PRODUCT_VOICE_DIRECTORY
Arguments contain only local files. Verification needs libsndfile (no network).
Original PCM masters are checked as evidence but not installed in the OTA.
"""
import argparse
from collections import Counter
import ctypes
import io
import hashlib
import json
from pathlib import Path
import tempfile
import wave
import zipfile

ARCHIVES = {
    "OGG-6-languages": "376f23c39a8be159b181e98f5dc46aa3a0544beb96cfa956110c349a6be5f1b6",
    "WAV-6-languages": "ac62b3164b1ecdedcf373ad2a2ef30fbe86bc28c6d869505c1ac24fc0cb08084",
    "Hindi-OGG": "b53405d25023789d6350d5d51fc72ff69a0b93e23362677b3e53cce292f27f57",
    "Hindi-WAV": "c3a9cf3d8d77ed70c9c60a11bf6aa7a4a00d85b0fcfeaacca757c67c7d3045b4",
}
COUNTS = {"tap": 6, "pat": 5, "shake": 2, "fall": 2}
KEYS = {f"{kind}_{i:02}" for kind, n in COUNTS.items() for i in range(1, n+1)}
LANGS = ("ru","en","es","zh","ja","ko","hi")
class Info(ctypes.Structure):
    _fields_ = [("frames",ctypes.c_longlong),("samplerate",ctypes.c_int),
                ("channels",ctypes.c_int),("format",ctypes.c_int),
                ("sections",ctypes.c_int),("seekable",ctypes.c_int)]

def digest(data):
    return hashlib.sha256(data).hexdigest()

def verified_zip(stage, key):
    p=stage/f"Blue-chan-Eleven-v4-B-{key}.zip"
    assert digest(p.read_bytes())==ARCHIVES[key], p
    z=zipfile.ZipFile(p)
    assert z.testzip() is None
    return z

def read_pack(stage,key,ext):
    with verified_zip(stage,key) as z:
        names=z.namelist()
        assert len(names)==len(set(names))
        manifest,=[s for s in names if s.endswith("manifest.json")]
        prefix=manifest.rsplit("/",1)[0]+"/" if "/" in manifest else ""
        data=json.loads(z.read(manifest))
        assert data["model"]=="eleven_v4"
        out={}
        for d in data["lines"]:
            k=d["key"]; lang=d["locale"]
            k0=(lang,k)
            assert k0 not in out and k in KEYS and d["event"]==k.rsplit("_",1)[0]
            assert d["text"].strip() and lang in LANGS
            assert d["audio"]==f"{lang}/{k}.{ext}"
            payload=z.read(prefix+d["audio"])
            assert digest(payload)==d["sha256"]
            out[k0]=d,payload
        wanted={"hi"} if key.startswith("Hindi") else set(LANGS)-{"hi"}
        assert set(out)=={(l,k) for k in KEYS for l in wanted}
        return out

def decoder():
    lib=ctypes.CDLL("libsndfile.so.1")
    lib.sf_open.argtypes=(ctypes.c_char_p,ctypes.c_int,ctypes.POINTER(Info))
    lib.sf_open.restype=ctypes.c_void_p
    lib.sf_readf_short.argtypes=(ctypes.c_void_p,ctypes.POINTER(ctypes.c_short),ctypes.c_longlong)
    lib.sf_readf_short.restype=ctypes.c_longlong
    lib.sf_error.argtypes=(ctypes.c_void_p,)
    lib.sf_error.restype=ctypes.c_int
    lib.sf_close.argtypes=(ctypes.c_void_p,)
    lib.sf_close.restype=ctypes.c_int
    return lib

def decode_ogg(lib, temp, payload):
    assert payload.startswith(b"OggS")
    temp.write_bytes(payload)
    inf=Info()
    f=lib.sf_open(bytes(temp),0x10,ctypes.byref(inf))
    assert f, "Ogg could not be opened"
    try:
        assert inf.frames>0 and inf.channels==1 and inf.samplerate==24000 and inf.format==0x200060
        arr=(ctypes.c_short*8192)()
        n=0
        while got:=lib.sf_readf_short(f,arr,8192):
            assert got>=0
            n+=got
        assert lib.sf_error(f)==0 and n==inf.frames
        return n
    finally:
        assert lib.sf_close(f)==0

def decode_pcm(payload):
    with wave.open(io.BytesIO(payload)) as f:
        assert f.getframerate()==24000 and f.getsampwidth()==2 and f.getnchannels()==1
        assert f.getcomptype()=="NONE"
        n=f.getnframes()
        assert n>0 and len(f.readframes(n))==2*n
        return n

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("stage",type=Path);parser.add_argument("target",type=Path)
    opt=parser.parse_args()
    base=read_pack(opt.stage,"OGG-6-languages","ogg")
    base.update(read_pack(opt.stage,"Hindi-OGG","ogg"))
    masters=read_pack(opt.stage,"WAV-6-languages","wav")
    masters.update(read_pack(opt.stage,"Hindi-WAV","wav"))
    assert set(base)==set(masters)=={(l,k) for l in LANGS for k in KEYS}
    translations=json.loads((opt.stage/"bluechan-hi.json").read_text())
    ordered=[f"{t}_{i:02}" for t,n in COUNTS.items() for i in range(1,n+1)]
    assert translations==[base["hi",k][0]["text"] for k in ordered]
    lib=decoder()
    with tempfile.TemporaryDirectory() as td:
        tmp=Path(td)/"test.ogg"
        out={}
        lines=[]
        for lang in LANGS:
            for k in ordered:
                ogg, payload=base[lang,k]
                wav, pcm=masters[lang,k]
                assert ogg["text"]==wav["text"] and ogg["duration_ms"]==wav["duration_ms"]
                assert ogg.get("source_sha256",wav["sha256"])==wav["sha256"]
                n=decode_ogg(lib,tmp,payload)
                n0=decode_pcm(pcm)
                assert abs(n-n0)<=320, (lang,k,n,n0)
                assert abs(n/24.-ogg["duration_ms"])<=16
                # Preserve all approved dialogue strings bit-for-bit.
                row={f:ogg[f] for f in ("locale","event","key","text","audio","duration_ms","sha256")}
                out[row["audio"]]=payload
                lines.append(row)
        assert Counter(s.rsplit(".",1)[-1] for s in out)=={"ogg":105}
        cat={"schema_version":1,"character":"Blue-chan","voice":"B","model":"eleven_v4",
             "locales":list(LANGS),"line_count":len(lines),"lines":lines}
        assert len(lines)==105
        out["manifest.json"]=(json.dumps(cat,ensure_ascii=False,indent=2)+chr(10)).encode()
        # Validate before performing any product asset writes. Preserve preexisting unrelated paths.
        existing={p.relative_to(opt.target).as_posix() for p in opt.target.rglob("*") if p.is_file()}
        if existing-set(out):
            raise SystemExit(f"Unexpected preexisting files: {sorted(existing-set(out))}")
        for f,b in out.items():
            dest=opt.target/f
            dest.parent.mkdir(parents=True,exist_ok=True)
            t=dest.with_name(dest.name+".voice-stage")
            t.write_bytes(b)
            t.replace(dest)
            assert digest(dest.read_bytes())==digest(b)
        print(f"Installed 105 verified Ogg Vorbis lines (7 locales), PCM masters checked separately at {opt.target}")
        print(f"manifest sha256={digest(out['manifest.json'])} archive hashes validated")
if __name__=="__main__":
    main()
