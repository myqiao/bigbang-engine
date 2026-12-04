program Prei_01;

uses
  Forms,
  Rei_01 in 'REI_01.PAS' {Rei40_01};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_01, Rei40_01);
  Application.Run;
end.
