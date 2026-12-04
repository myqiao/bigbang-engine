program Prei_39;

uses
  Forms,
  REI_39 in 'REI_39.pas' {Rei40_39},
  Rei_39s in 'Rei_39s.pas' {Rei40_39s};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_39, Rei40_39);
  Application.CreateForm(TRei40_39s, Rei40_39s);
  Application.Run;
end.
