# Makes app/src/main/assets/emoji_words from Unicode CLDR.
# Run it in a folder with these unpacked, then pass the output folder:
#   a/package/  cldr-json/cldr-annotations-full of github.com/unicode-org/cldr-json (49.1.0 used)
#   d/package/  cldr-json/cldr-annotations-derived-full of the same
#   aar/  androidx.emoji2:emoji2-emojipicker
import json,os,sys
RAW='aar/res/raw/emoji_category_%s.csv'
cats='emotions people animals_nature food_drink travel_places activity objects symbols flags'.split()
order=[]
for c in cats:
    for line in open(RAW%c,encoding='utf8'):
        e=line.strip().split(',')[0]
        if e and e not in order: order.append(e)
out=sys.argv[1]; os.makedirs(out,exist_ok=True)
strip=lambda s:s.replace('\ufe0f','')
miss=set()
for lang in 'en ar es fr it tr he'.split():
    m={}
    for pack,key in (('a','annotations'),('d','annotationsDerived')):
        sub='annotations' if pack=='a' else 'annotationsDerived'
        p=f'{pack}/package/{sub}/{lang}/annotations.json'
        d=json.load(open(p,encoding='utf8'))[key]['annotations']
        for k,v in d.items(): m[strip(k)]=v
    n=0
    with open(f'{out}/{lang}.txt','w',encoding='utf8',newline='\n') as f:
        for e in order:
            v=m.get(strip(e))
            if not v: miss.add((lang,e)); continue
            words=[]
            for w in v.get('tts',[])+v.get('default',[]):
                if w not in words: words.append(w)
            f.write(e+'\t'+'|'.join(words)+'\n'); n+=1
    print(lang,n,len(order),os.path.getsize(f'{out}/{lang}.txt'))
print(len(miss),list(miss)[:10])
