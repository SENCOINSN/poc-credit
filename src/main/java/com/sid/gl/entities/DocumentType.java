package com.sid.gl.entities;

import lombok.Getter;

public enum DocumentType {
    CIN("CIN",true),
    PASSPORT("PASSPORT",false),
    JUSTIFICATIF_DOMICILE("JUSTIFICATIF_DOMICILE",true),
    BULLETIN_SALAIRE("BULLETIN_SALAIRE",true),
    RELEVE_BANCAIRE("RELEVE_BANCAIRE",false),
    AVIS_IMPOSITION("AVIS_IMPOSITION",false),
    TITRE_PROPRIETE("TITRE_PROPRIETE",false),
    DEVIS("DEVIS",false),
    AUTRE("AUTRE",false);


    @Getter
    private  boolean required;
    @Getter
    private String type;

    DocumentType(String justificatifDomicile, boolean b) {
        this.type = justificatifDomicile;
        this.required = b;
    }

    public static int lenghtDocRequired(){
        int count = 0;
        for(DocumentType doc:DocumentType.values()){
            if(doc.isRequired()){
                count++;
            }
        }
        return count;
    }
}
